#!/usr/bin/env python3
"""Synchronize Weblate components safely, handling async tasks (202) and lock contention (423)."""

import argparse
import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

DEFAULT_API_BASE = "https://hosted.weblate.org/api/components/rhythm"
DEFAULT_COMPONENTS = ("strings", "metadata")


class WeblateClient:
    """Minimal Weblate REST client using standard-library urllib."""

    def __init__(self, token: str, api_base: str = DEFAULT_API_BASE, timeout_s: float = 60.0):
        self.token = token
        self.api_base = api_base.rstrip("/")
        parsed = urllib.parse.urlsplit(self.api_base)
        self.origin = f"{parsed.scheme}://{parsed.netloc}/"
        self.timeout_s = timeout_s

    def request(self, method: str, url: str, data: dict | None = None) -> tuple[int, dict]:
        """Execute an HTTP request and return (status_code, json_dict)."""
        encoded = urllib.parse.urlencode(data).encode("utf-8") if data is not None else None
        headers = {
            "Authorization": f"Token {self.token}",
            "User-Agent": "Rhythm-Weblate-Sync/1.0",
        }
        req = urllib.request.Request(url, data=encoded, headers=headers, method=method)
        try:
            with urllib.request.urlopen(req, timeout=self.timeout_s) as resp:
                raw = resp.read().decode("utf-8", errors="replace")
                return resp.status, _parse_json(raw)
        except urllib.error.HTTPError as err:
            raw = err.read().decode("utf-8", errors="replace")
            return err.code, _parse_json(raw)
        except urllib.error.URLError as err:
            return 0, {"detail": str(err.reason)}

    def component_url(self, component: str, suffix: str) -> str:
        return f"{self.api_base}/{component}/{suffix.lstrip('/')}"

    def is_trusted_task_url(self, task_url: str | None) -> bool:
        return bool(task_url) and task_url.startswith(self.origin)


def _parse_json(raw: str) -> dict:
    if not raw.strip():
        return {}
    try:
        parsed = json.loads(raw)
        return parsed if isinstance(parsed, dict) else {"value": parsed}
    except json.JSONDecodeError:
        return {"detail": raw.strip()}


def _is_truthy(val) -> bool:
    if isinstance(val, bool):
        return val
    return str(val).strip().lower() in ("true", "1", "yes")


def _extract_task_url(payload: dict) -> str | None:
    task_url = payload.get("task_url")
    if isinstance(task_url, str) and "/api/tasks/" in task_url:
        return task_url
    url = payload.get("url")
    if isinstance(url, str) and "/api/tasks/" in url:
        return url
    return None


def wait_for_task(
    client: WeblateClient,
    task_url: str,
    timeout_s: float = 180.0,
    poll_interval_s: float = 3.0,
    sleep_fn=time.sleep,
    monotonic_fn=time.monotonic,
) -> tuple[bool, dict]:
    """Poll a Weblate background task URL until it completes or times out."""
    if not client.is_trusted_task_url(task_url):
        return False, {"detail": f"Refusing untrusted task_url: {task_url}"}

    deadline = monotonic_fn() + timeout_s
    while True:
        code, data = client.request("GET", task_url)
        if code == 404:
            return True, {"detail": "Task already completed"}
        if code == 200:
            if data.get("completed") is True:
                ok = data.get("result") is not False
                return ok, data
        elif code not in (202, 423):
            return False, {"http_code": code, **data}

        if monotonic_fn() >= deadline:
            return False, {"detail": f"Timed out waiting for Weblate task {task_url}"}
        sleep_fn(poll_interval_s)


def run_repo_operation(
    client: WeblateClient,
    component: str,
    operation: str,
    max_wait_s: float = 150.0,
    sleep_fn=time.sleep,
    monotonic_fn=time.monotonic,
) -> tuple[bool, dict]:
    """Run pull/commit/push, waiting for queued tasks (202) and busy locks (423)."""
    url = client.component_url(component, "repository/")
    deadline = monotonic_fn() + max_wait_s
    backoff_s = 5.0

    while True:
        code, data = client.request("POST", url, data={"operation": operation})
        print(f"  {operation}: HTTP {code}")

        if code == 200:
            detail = str(data.get("detail", ""))
            detail_lower = detail.lower()
            ok = data.get("result", True) is not False and "conflict" not in detail_lower and "error" not in detail_lower
            return ok, data

        if code == 202:
            task_url = _extract_task_url(data)
            if not task_url:
                return True, data
            print(f"  {operation}: queued background task {task_url}")
            remaining = max(10.0, deadline - monotonic_fn())
            return wait_for_task(
                client,
                task_url,
                timeout_s=remaining,
                sleep_fn=sleep_fn,
                monotonic_fn=monotonic_fn,
            )

        if code == 423:
            if monotonic_fn() >= deadline:
                return False, {"http_code": 423, **data}
            task_url = _extract_task_url(data)
            if task_url:
                print(f"  {operation}: HTTP 423 (busy), waiting on {task_url}")
                remaining = max(5.0, deadline - monotonic_fn())
                wait_for_task(
                    client,
                    task_url,
                    timeout_s=remaining,
                    sleep_fn=sleep_fn,
                    monotonic_fn=monotonic_fn,
                )
            else:
                wait_s = min(backoff_s, max(1.0, deadline - monotonic_fn()))
                print(f"  {operation}: HTTP 423 (locked), retrying in {wait_s:.0f}s")
                sleep_fn(wait_s)
                backoff_s = min(10.0, backoff_s + 2.0)
            continue

        return False, {"http_code": code, **data}


def get_repo_status(
    client: WeblateClient,
    component: str,
    max_wait_s: float = 60.0,
    sleep_fn=time.sleep,
    monotonic_fn=time.monotonic,
) -> dict:
    """Read repository state, retrying briefly if Weblate reports 423 Locked."""
    url = client.component_url(component, "repository/")
    deadline = monotonic_fn() + max_wait_s
    while True:
        code, data = client.request("GET", url)
        if code == 200:
            return data
        if code == 423 and monotonic_fn() < deadline:
            sleep_fn(3.0)
            continue
        return {"http_code": code, **data}


def set_component_lock(client: WeblateClient, component: str, locked: bool) -> bool:
    url = client.component_url(component, "lock/")
    code, _ = client.request("POST", url, data={"lock": "true" if locked else "false"})
    action = "lock" if locked else "unlock"
    print(f"  {action}: HTTP {code}")
    return code == 200


def sync_component(
    client: WeblateClient,
    component: str,
    force_flush: bool = False,
    sleep_fn=time.sleep,
    monotonic_fn=time.monotonic,
) -> None:
    """Lock, pull, verify merge state, commit pending units, push if needed, then unlock."""
    print(f"== {component} ==")
    locked = set_component_lock(client, component, True)
    if not locked:
        print(f"::warning::Failed to lock {component} - proceeding anyway.")

    try:
        pull_ok, pull_info = run_repo_operation(
            client, component, "pull", sleep_fn=sleep_fn, monotonic_fn=monotonic_fn
        )
        status = get_repo_status(client, component, sleep_fn=sleep_fn, monotonic_fn=monotonic_fn)

        merge_failure = status.get("merge_failure")
        needs_merge = _is_truthy(status.get("needs_merge", False))

        if merge_failure:
            print(f"::warning::Pull for {component} hit merge failure: {merge_failure} - skipping flush.")
            return
        if not pull_ok:
            detail = pull_info.get("detail") or pull_info.get("log") or pull_info
            print(f"::warning::Pull for {component} did not complete ({detail}) - skipping flush.")
            return
        if needs_merge:
            print(f"::warning::Repository for {component} still needs merge after pull - skipping flush.")
            return

        commit_ok, commit_info = run_repo_operation(
            client, component, "commit", sleep_fn=sleep_fn, monotonic_fn=monotonic_fn
        )
        if not commit_ok:
            detail = commit_info.get("detail") or commit_info.get("log") or commit_info
            print(f"::warning::Commit failed for {component}: {detail}")
            return

        after = get_repo_status(client, component, sleep_fn=sleep_fn, monotonic_fn=monotonic_fn)
        needs_push = _is_truthy(after.get("needs_push", False))
        print(f"  status after commit: needs_push={needs_push}")

        if force_flush or needs_push:
            push_ok, push_info = run_repo_operation(
                client, component, "push", sleep_fn=sleep_fn, monotonic_fn=monotonic_fn
            )
            if not push_ok:
                detail = push_info.get("detail") or push_info.get("log") or push_info
                print(f"::warning::Push failed for {component}: {detail}")
        else:
            print("  No push needed.")
    finally:
        if locked:
            set_component_lock(client, component, False)


def main() -> int:
    parser = argparse.ArgumentParser(description="Sync Rhythm Weblate components.")
    parser.add_argument("--force-flush", action="store_true", help="Push even if needs_push is false")
    parser.add_argument("--components", nargs="+", default=list(DEFAULT_COMPONENTS))
    args = parser.parse_args()

    token = os.environ.get("WEBLATE_TOKEN", "").strip()
    if not token:
        print("::warning::WEBLATE_TOKEN not set - skipping Weblate sync. Add it in repo Settings -> Secrets -> Actions.")
        return 0

    client = WeblateClient(token=token)
    for component in args.components:
        sync_component(client, component, force_flush=args.force_flush)
    return 0


if __name__ == "__main__":
    sys.exit(main())
