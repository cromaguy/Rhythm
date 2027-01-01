/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.streaming.data.provider

import android.content.ContextWrapper
import android.content.SharedPreferences
import chromahub.rhythm.app.features.local.presentation.screens.RemoteExplorerPath
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class StreamingFolderBrowsingTest {

    private lateinit var mockServer: MockWebServer

    @Before
    fun setUp() {
        mockServer = MockWebServer()
        mockServer.start()
    }

    @After
    fun tearDown() {
        mockServer.close()
    }

    @Test
    fun remoteExplorerPath_encodesNavigatesAndBuildsReadableBreadcrumbs() {
        val unifiedRoot = RemoteExplorerPath.serviceRootPath("jellyfin")
        assertTrue(RemoteExplorerPath.isRemotePath(unifiedRoot))
        assertNull(RemoteExplorerPath.currentFolderId(unifiedRoot))
        assertEquals("jellyfin", RemoteExplorerPath.serviceId(unifiedRoot))

        val path1 = RemoteExplorerPath.appendSegment(unifiedRoot, "jellyfin", "lib/1", "Music: FLAC")
        val path2 = RemoteExplorerPath.appendSegment(path1, "jellyfin", "artist-42", "Pink Floyd")

        assertEquals("lib/1", RemoteExplorerPath.currentFolderId(path1))
        assertEquals("Music: FLAC", RemoteExplorerPath.currentFolderName(path1))
        assertEquals("artist-42", RemoteExplorerPath.currentFolderId(path2))
        assertEquals("Pink Floyd", RemoteExplorerPath.currentFolderName(path2))

        assertEquals(path1, RemoteExplorerPath.parentPath(path2, allowServiceRoot = true))
        assertEquals(unifiedRoot, RemoteExplorerPath.parentPath(path1, allowServiceRoot = true))
        assertNull(RemoteExplorerPath.parentPath(path1, allowServiceRoot = false))
        assertNull(RemoteExplorerPath.parentPath(unifiedRoot, allowServiceRoot = true))

        val goBreadcrumbs = RemoteExplorerPath.breadcrumbSegments(
            path = path2,
            serviceDisplayName = "Jellyfin",
            includeServiceRoot = false
        )
        assertEquals(listOf("Music: FLAC" to path1, "Pink Floyd" to path2), goBreadcrumbs)

        val unifiedBreadcrumbs = RemoteExplorerPath.breadcrumbSegments(
            path = path2,
            serviceDisplayName = "Jellyfin",
            includeServiceRoot = true
        )
        assertEquals(
            listOf("Jellyfin" to unifiedRoot, "Music: FLAC" to path1, "Pink Floyd" to path2),
            unifiedBreadcrumbs
        )
    }

    @Test
    fun subsonicGetFolderContents_navigatesMultipleMusicFoldersIndexesAndDirectory() = runBlocking {
        mockServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val url = request.url
                return when (url.encodedPath) {
                    "/rest/ping.view" -> subsonicOk()
                    "/rest/getMusicFolders.view" -> subsonicOk(
                        ""","musicFolders":{"musicFolder":[{"id":1,"name":"Music"},{"id":2,"name":"Audiobooks"}]}"""
                    )
                    "/rest/getIndexes.view" -> {
                        val mfId = url.queryParameter("musicFolderId")
                        assertEquals("1", mfId)
                        subsonicOk(
                            ""","indexes":{"lastModified":1234,"index":[{"name":"A","artist":[{"id":"dir-10","name":"Artist Ten"}]}],"child":{"id":"root-song","title":"Loose Intro","artist":"Various","album":"Singles","duration":90,"isDir":false,"suffix":"mp3"}}"""
                        )
                    }
                    "/rest/getMusicDirectory.view" -> {
                        assertEquals("dir-10", url.queryParameter("id"))
                        subsonicOk(
                            ""","directory":{"id":"dir-10","name":"Artist Ten","child":[{"id":"dir-11","title":"Live Bootlegs","isDir":true},{"id":"tr-101","title":"Opening","artist":"Artist Ten","album":"Live","duration":240,"bitRate":980,"samplingRate":48000,"channelCount":2,"suffix":"flac","isDir":false}]}"""
                        )
                    }
                    else -> MockResponse.Builder().code(404).build()
                }
            }
        }

        val httpClient = OkHttpClient.Builder().readTimeout(2, TimeUnit.SECONDS).build()
        val client = SubsonicApiClient(MockContext(), httpClient, libraryFetchRetryDelayMs = 10)
        assertTrue(client.login(mockServer.url("/").toString(), "user", "pass", saveCredentials = false).isSuccess)

        val roots = client.getFolderContents(null).getOrThrow()
        assertEquals(2, roots.folders.size)
        assertEquals("Music", roots.folders[0].name)

        val indexContents = client.getFolderContents(roots.folders[0].providerId).getOrThrow()
        assertEquals(1, indexContents.folders.size)
        assertEquals("dir-10", indexContents.folders[0].providerId)
        assertEquals(1, indexContents.songs.size)
        assertEquals("root-song", indexContents.songs[0].providerId)

        val dirContents = client.getFolderContents("dir-10").getOrThrow()
        assertEquals(1, dirContents.folders.size)
        assertEquals("Live Bootlegs", dirContents.folders[0].name)
        assertEquals(1, dirContents.songs.size)
        assertEquals("tr-101", dirContents.songs[0].providerId)
        assertEquals("flac", dirContents.songs[0].codec)
        assertEquals(48_000, dirContents.songs[0].sampleRate)
    }

    @Test
    fun jellyfinGetFolderContents_filtersAudioViewsAndParsesNestedFoldersAndTracks() = runBlocking {
        mockServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val url = request.url
                return when (url.encodedPath) {
                    "/System/Info/Public" -> MockResponse.Builder()
                        .body("""{"ServerName":"Test Jellyfin","Version":"10.9.0","Id":"srv-1"}""")
                        .build()
                    "/Users/AuthenticateByName" -> MockResponse.Builder()
                        .body("""{"AccessToken":"tok-abc","User":{"Id":"usr-1"}}""")
                        .build()
                    "/Users/usr-1/Views" -> MockResponse.Builder()
                        .body(
                            """{"Items":[{"Id":"view-music","Name":"FLAC Library","CollectionType":"music","ChildCount":120},{"Id":"view-movies","Name":"Movies","CollectionType":"movies","ChildCount":50}]}"""
                        )
                        .build()
                    "/Users/usr-1/Items" -> {
                        assertEquals("view-music", url.queryParameter("ParentId"))
                        assertEquals("false", url.queryParameter("Recursive"))
                        MockResponse.Builder()
                            .body(
                                """{"TotalRecordCount":2,"Items":[{"Id":"jf-dir-1","Name":"Radiohead","Type":"Folder","IsFolder":true,"ChildCount":9},{"Id":"jf-song-1","Name":"Everything In Its Right Place","Type":"Audio","MediaType":"Audio","IsFolder":false,"Album":"Kid A","Artists":["Radiohead"],"RunTimeTicks":2510000000,"MediaSources":[{"Container":"flac","Bitrate":1050000,"MediaStreams":[{"Type":"Audio","SampleRate":44100,"Channels":2}]}]}]}"""
                            )
                            .build()
                    }
                    else -> MockResponse.Builder().code(404).build()
                }
            }
        }

        val httpClient = OkHttpClient.Builder().readTimeout(2, TimeUnit.SECONDS).build()
        val client = JellyfinApiClient(MockContext(), httpClient, httpClient)
        assertTrue(client.login(mockServer.url("/").toString(), "user", "pass", saveCredentials = false).isSuccess)

        val views = client.getFolderContents(null).getOrThrow()
        assertEquals(1, views.folders.size)
        assertEquals("view-music", views.folders[0].providerId)
        assertEquals("FLAC Library", views.folders[0].name)

        val inside = client.getFolderContents("view-music").getOrThrow()
        assertEquals(1, inside.folders.size)
        assertEquals("Radiohead", inside.folders[0].name)
        assertEquals(9, inside.folders[0].songCount)
        assertEquals(1, inside.songs.size)
        assertEquals("Everything In Its Right Place", inside.songs[0].title)
        assertEquals(251_000L, inside.songs[0].durationMs)
        assertEquals("flac", inside.songs[0].codec)
        assertEquals(44_100, inside.songs[0].sampleRate)
    }

    private fun subsonicOk(customFields: String = ""): MockResponse = MockResponse.Builder()
        .body("""{"subsonic-response":{"status":"ok","version":"1.16.1"$customFields}}""")
        .build()

    private class MockContext : ContextWrapper(null) {
        private val prefs = ConcurrentHashMap<String, Any>()
        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = SimplePrefs(prefs)
    }

    private class SimplePrefs(private val storage: MutableMap<String, Any>) : SharedPreferences {
        override fun getAll(): Map<String, *> = storage
        override fun getString(key: String, defValue: String?) = storage[key] as? String ?: defValue
        override fun getStringSet(key: String, defValues: Set<String>?) =
            @Suppress("UNCHECKED_CAST") (storage[key] as? Set<String> ?: defValues)
        override fun getInt(key: String, defValue: Int) = storage[key] as? Int ?: defValue
        override fun getLong(key: String, defValue: Long) = storage[key] as? Long ?: defValue
        override fun getFloat(key: String, defValue: Float) = storage[key] as? Float ?: defValue
        override fun getBoolean(key: String, defValue: Boolean) = storage[key] as? Boolean ?: defValue
        override fun contains(key: String) = storage.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener) = Unit
        override fun edit(): SharedPreferences.Editor = SimpleEditor(storage)
    }

    private class SimpleEditor(private val storage: MutableMap<String, Any>) : SharedPreferences.Editor {
        private val updates = HashMap<String, Any?>()
        private var clearAll = false
        override fun putString(key: String, value: String?) = apply { updates[key] = value }
        override fun putStringSet(key: String, values: Set<String>?) = apply { updates[key] = values }
        override fun putInt(key: String, value: Int) = apply { updates[key] = value }
        override fun putLong(key: String, value: Long) = apply { updates[key] = value }
        override fun putFloat(key: String, value: Float) = apply { updates[key] = value }
        override fun putBoolean(key: String, value: Boolean) = apply { updates[key] = value }
        override fun remove(key: String) = apply { updates[key] = this }
        override fun clear() = apply { clearAll = true }
        override fun commit() = true.also { apply() }
        override fun apply() {
            if (clearAll) storage.clear()
            updates.forEach { (k, v) ->
                if (v === this) storage.remove(k)
                else if (v != null) storage[k] = v
                else storage.remove(k)
            }
        }
    }
}
