const fs = require('fs');
const path = require('path');
// Small JSON file with debounced, atomic writes.
class Store {
  constructor(file, defaults) {
    this.file = file;
    this.data = structuredClone(defaults);
    try {
      const saved = JSON.parse(fs.readFileSync(file, 'utf8'));
      this.data = Array.isArray(defaults) ? saved : { ...this.data, ...saved };
    } catch (e) {
      // Keep an unreadable file for recovery instead of silently overwriting it.
      if (e.code !== 'ENOENT') { try { fs.copyFileSync(file, file + '.corrupt'); } catch {} }
    }
  }
  save() { clearTimeout(this.t); this.t = setTimeout(() => this.flush(), 400); }
  flush() {
    clearTimeout(this.t);
    fs.mkdirSync(path.dirname(this.file), { recursive: true });
    fs.writeFileSync(this.file + '.tmp', JSON.stringify(this.data));
    fs.renameSync(this.file + '.tmp', this.file);
  }
}
module.exports = { Store };
