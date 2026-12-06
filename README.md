# poi-nav

Karoo extension based on the [karoo-ext template](https://github.com/hammerheadnav/karoo-ext-template), using [karoo-ext 1.1.9](https://github.com/hammerheadnav/karoo-ext/releases/tag/1.1.9) (KOS 1.634.2440 or later).

The app registers an empty extension with id `poi-nav` so Karoo can discover it. It does not provide data fields yet.

## GitHub Packages

`io.hammerhead:karoo-ext` is resolved from GitHub Packages. Add your GitHub username and a personal access token with `read:packages` to `local.properties` (gitignored):

```properties
gpr.user=YOUR_GITHUB_USERNAME
gpr.key=YOUR_GITHUB_TOKEN
```

A Gradle property of the same name is used when the file does not contain that key. The `USERNAME` and `TOKEN` environment variables are used together when neither source is set. On Windows, `USERNAME` alone is the account name and is ignored.

## Build

```bash
./gradlew :app:assembleDebug
```

[karoo-ext documentation](https://hammerheadnav.github.io/karoo-ext/index.html)
