# Google login + cloud save: one-time setup

The app code is ready. Google needs a free Firebase project that knows your app. Without `google-services.json`
the app still builds and works; the Login screen just says login is not set up.

1. Go to https://console.firebase.google.com -> Add project (any name, analytics off is fine).
2. Project overview -> Add app -> Android.
   - Package name: `com.example.liveclockwalls`
   - Debug signing certificate SHA-1: `2D:CA:71:C4:40:DF:80:26:CD:87:0A:53:A0:74:03:86:00:D6:0F:6E`
     (this is the key committed as `app/clocked-debug.keystore`)
3. Download `google-services.json` and put it in the `app/` folder of the repo
   (Termux: `cp ~/storage/downloads/google-services.json ~/Clocked/app/`).
4. Build -> Authentication -> Get started -> Sign-in method -> Google -> Enable -> Save.
5. Build -> Firestore Database -> Create database (production mode). Then Rules tab, paste and Publish:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
  }
}
```
6. `git add -A && git commit -m "Add google-services.json" && git push` and install the new APK.

If you later change the signing key, add its new SHA-1 in Project settings -> your Android app and download a fresh
`google-services.json`. Keep the repository private.

What is saved to your account: lock screen customisations, favourites, which wallpaper is on which screen, and the app theme.
Photos you add with "+ My photo" stay on the phone.
