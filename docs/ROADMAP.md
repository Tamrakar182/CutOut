# Roadmap

Gaps seen in the README and the code. There is no schedule.

- [ ] MediaPipe adds the internet permission and can send usage statistics. Collector uses the same models and removes both permissions in its manifest.
- [ ] Photos are edited and saved at no more than 1920 px on the long side.
- [ ] Only 64-bit ARM phones.
- [ ] The photo and its undo steps are kept in memory only, so they are lost when Android ends the app.
- [ ] The device tests don't run on GitHub, only the unit tests do.
- [ ] MediaPipe stays at 1.4; `.github/dependabot.yml` skips 1.5.
- [ ] The code has no licence file.
