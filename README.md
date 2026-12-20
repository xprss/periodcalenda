# Ciclo

Calendario mestruale per Android, ridotto all'essenziale: **inizia, un tocco; finisce, un tocco.**

## Cosa fa

- **Un pulsante grande**: "Inizio ciclo" quando arriva, "Fine ciclo" quando finisce. Nient'altro da compilare.
  Ti sei sbagliata/o? Il messaggio in basso ha "Annulla".
- **Widget per la home** (2×2, ridimensionabile): mostra lo stato ("Giorno 3", "Tra 5 giorni", "2 giorni di ritardo")
  e ha lo stesso pulsante **Inizio ciclo / Fine ciclo**: registra subito, senza aprire l'app.
- **Previsione** del prossimo ciclo in base alla tua cadenza.
- **Cadenza personalizzabile** in Impostazioni: durata del ciclo (18–60 giorni) e delle mestruazioni (1–14 giorni).
  Dopo qualche ciclo l'app ti propone la tua media reale con un tocco su "Usa".
- **Promemoria** (facoltativi): una notifica **2 giorni** e **1 giorno** prima del ciclo previsto, alle 9:00,
  con il pulsante "Sono iniziate".
- **Calendario** con i giorni registrati (pieni) e previsti (contornati). Tocca un giorno passato per segnare
  inizio o fine in quella data, o per eliminare un ciclo. "Scegli un altro giorno…" serve se hai dimenticato di segnarlo.
- **Descrizione** per ogni ciclo (sintomi, umore, flusso…): "Aggiungi una descrizione" sotto il pulsante mentre
  il ciclo è in corso, oppure tocca un ciclo nello storico o un suo giorno nel calendario.
- **Storico** con la durata di ogni ciclo e la sua descrizione.
- **Fine automatica** (facoltativa, in Impostazioni): se dimentichi di toccare "Fine ciclo", il ciclo si chiude da solo
  quando ha raggiunto la durata delle mestruazioni impostata. Senza questa opzione l'app ti chiede se hai dimenticato
  di segnare la fine e dopo 14 giorni chiude comunque il ciclo con la durata impostata.
- **Lingua**: italiano o inglese, da scegliere in Impostazioni (di base segue la lingua del telefono). Vale anche per
  widget e notifiche. Tema chiaro e scuro.

## Privacy

L'app **non ha il permesso di accedere a internet**: i dati restano solo nel telefono, nella memoria privata dell'app.
Chiede le notifiche (per i promemoria, solo se li attivi) e l'avvio del telefono (per riprogrammarli).
La libreria WorkManager, che programma i promemoria, aggiunge da sé alcuni permessi tecnici (stato della rete,
wake lock, servizio in primo piano): nessuno di questi permette di inviare dati fuori dal telefono.

## Scaricare e installare l'APK

1. Apri la pagina **Releases** del repository dal telefono e scarica `Ciclo-v….apk` dalla release **latest**.
   La trovi anche come artifact di ogni esecuzione in **Actions**.
2. Aprilo e consenti l'installazione di app da questa fonte.
3. Per il widget: tieni premuto sulla home → Widget → **Ciclo**.

Ogni nuova build ha un `versionCode` più alto e la stessa firma, quindi si installa sopra la precedente senza perdere i dati.

## CI/CD

La workflow `.github/workflows/android.yml` parte a ogni push, a ogni pull request e a mano (workflow_dispatch):

1. esegue i test della logica (`:core:test`) e quelli dell'app con Robolectric (`:app:testDebugUnitTest`);
2. compila l'APK **release** minificato e **firmato** (`:app:assembleRelease`) e ne verifica la firma con `apksigner`;
3. carica l'APK come artifact;
4. su ogni push sul branch principale (`master`) aggiorna la release **`latest`** con l'APK allegato;
   su un tag `v*` (per esempio `v1.2.0`) crea una release con quella versione.

### Firma dell'APK

Senza configurare nulla, l'APK viene firmato con il keystore di riserva `signing/fallback-release.jks`
(alias `ciclo`, password `ciclo-public-fallback`). Funziona subito e la firma resta sempre la stessa,
**ma è pubblica**: chiunque potrebbe firmare un APK che si installa sopra il tuo. Per uso personale va bene;
per distribuirla, usa una chiave tua:

```bash
keytool -genkeypair -v -keystore ciclo-release.jks -storetype PKCS12 -alias ciclo -keyalg RSA -keysize 2048 -validity 10000
```

```bash
base64 -w0 ciclo-release.jks
```

Poi in GitHub → Settings → Secrets and variables → Actions aggiungi:

| Secret | Valore |
| --- | --- |
| `SIGNING_KEYSTORE_BASE64` | l'output di `base64` |
| `SIGNING_STORE_PASSWORD` | la password del keystore |
| `SIGNING_KEY_ALIAS` | `ciclo` (o l'alias scelto) |
| `SIGNING_KEY_PASSWORD` | la password della chiave (per PKCS12 è la stessa del keystore) |

Conserva il file `.jks` in un posto sicuro: senza, non potrai più aggiornare l'app installata.
Attenzione: cambiando chiave, la prima installazione con la nuova firma richiede di disinstallare
la versione precedente (e quindi di perdere i dati salvati): meglio farlo subito.

## Sviluppo

Serve JDK 17 e l'Android SDK (compileSdk 35).

```bash
./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug
```

- `core/`: logica pura in Kotlin, senza Android (registrazione dei cicli, previsioni, promemoria), con test JUnit.
- `app/`: UI in Jetpack Compose, widget (`AppWidgetProvider` + `RemoteViews`), promemoria con WorkManager,
  dati in SharedPreferences.
