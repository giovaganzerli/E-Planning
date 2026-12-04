# decathlon-eplanning

Progetto indipendente per consultare i planning E‑Planning/Effiplan ed esportarli
in PDF. Non è un'applicazione ufficiale aziendale.

Repository: [giovaganzerli/decathlon-eplanning](https://github.com/giovaganzerli/decathlon-eplanning).

## Struttura

```text
decathlon-eplanning/
├── app-android/       # Progetto Android completo, Gradle, test e script di rilascio
├── web-exporter/      # Export web su Google Apps Script e bookmarklet
├── .github/           # Workflow GitHub Actions
└── AGENTS.md          # Regole del repository
```

### App Android

Documentazione: [app-android/README.md](app-android/README.md).

```sh
cd app-android
./gradlew :app:lintDebug
./gradlew :app:publishDebugApk
```

Configurazione locale in `app-android/secrets.properties` (ignorata da Git).
L'unico APK distribuibile localmente rimane in
`app-android/app/build/outputs/apk/debug/`.
Le note di rilascio Android sono in `app-android/RELEASE_NOTES.md`.

### Export web

Documentazione: [web-exporter/README.md](web-exporter/README.md).

```sh
node web-exporter/tests/test-server.mjs
python3 web-exporter/scripts/package.py
```

## Pubblicazione e compatibilità

I push su `main` pubblicano una release Android firmata tramite
[GitHub Actions](.github/workflows/publish.yml). Gli aggiornamenti dell'export web
si distribuiscono separatamente su Apps Script.

Il nuovo nome del repository non cambia l'`applicationId`, la firma Android, gli
account, le preferenze salvate o i nomi/indirizzi dei portali esterni.
Non pubblicare credenziali, origini operative o chiavi di firma.
