# Publish this project to GitHub

The GitHub integration available during this build can read repositories and write repository files, but it does not expose the repository-creation operation. I therefore kept the two existing `johnr1sh/Halcyon` repositories untouched and prepared this standalone project for a new remote.

Recommended repository: **`johnr1sh/Halcyon-Agent`** (private until you choose to publish it).

After creating an empty GitHub repository with that name, from this project directory run:

```bash
git remote add origin https://github.com/johnr1sh/Halcyon-Agent.git
git push -u origin main
```

The included GitHub Actions workflow will then run the JVM tests, build the debug APK and upload the APK as a workflow artifact.
