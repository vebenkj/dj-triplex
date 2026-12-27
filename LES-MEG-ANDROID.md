# DJ Triplex – Android-app

Appen viser DJ-konsollet fra https://vebenkj.github.io/dj-triplex/dj.html. Den henter alltid nyeste versjon derfra, men spiller stemmen gjennom Android:
- **Spotify dempes automatisk** mens DJ-en snakker (samme mekanisme som GPS-stemmer), og skrus opp igjen etterpå.
- **DJ-en holder seg i gang** selv om skjermen slukkes eller du bytter app (varsel: «DJ Triplex er på lufta»).
- Tilbake-knappen lukker ikke DJ-en ved et uhell.
- Uten ElevenLabs bruker den telefonens norske stemme.

## Bygging
GitHub bygger appen automatisk når noe i `android`-mappa endres. Se fanen **Actions**.

## Installer på telefonen
1. Åpne https://github.com/vebenkj/dj-triplex/releases/latest på telefonen og last ned **DJ-Triplex.apk**.
2. Åpne filen. Android spør om du vil tillate installering fra nettleseren: si ja, og installer.
3. Åpne DJ Triplex, tillat varsler.

## Første gang i appen
- Åpne Spotify-appen og spill en låt kort, så telefonen dukker opp som enhet.
- Oppsett → Logg inn på Spotify. Bruk e-post og passord (innlogging med Google/Facebook virker ikke i apper som denne).
- Lim inn nøklene til Claude, ElevenLabs og ntfy på nytt. Appen har egen lagring.
- «Når DJ-en snakker» skal stå på **Demp musikken**.
- Volum: på telefonen styrer musikk-glideren hele mediavolumet. Bruk heller volumknappene på telefonen.

## Nye versjoner
Endringer i dj.html kommer automatisk i appen. Bygges selve APK-en på nytt, får den ny signeringsnøkkel: avinstaller da den gamle appen først, og legg inn nøklene på nytt.
