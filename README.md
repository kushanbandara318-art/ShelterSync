# Shelter Sync — Android disaster shelter & evacuation support app

Shelter Sync is an Android application built in Java for finding shelter information, preparing an evacuation assistance request, recording local hazards and opening a destination in a map application. The interface is icon-led, uses a high-contrast red and warm-white palette, and offers English/Sinhala labels plus an Easy Read mode.

> **Safety boundary:** This is an academic application. Bundled shelter records, capacity figures and coordinates are illustrative; community submissions are user-provided and not verified. A map link can open Google Maps, but coordinates are not verified evacuation destinations or safe routes. Evacuation requests, reports and check-ins remain local-only; they are not sent to emergency services. In a real emergency, follow official instructions and call the relevant emergency service.

## Project features

### 1. Home and quick actions
- Visual emergency hero artwork and emergency notice.
- Current weather for the configured Colombo sample coordinates through the Open-Meteo Forecast API.
- Large icon-led actions for shelter search, evacuation requests, shelter map and hazard reports.
- Four quick-dial emergency contact tiles: Police 119, Fire & Rescue 110, Ambulance 1990 and Disaster Management Centre 117.
- Recent records read from SQLite.

### 2. Shelter directory
- RecyclerView list with shelter name, sample area and sample available-space count.
- New shelter listings are saved in SQLite on the device.
- Text search across names, areas and facility descriptions.
- Filter chips for all, available, accessible and medical/first-aid facilities.
- Detail view showing facilities and availability.
- Record a local check-in with a validated group size.
- Share a destination link.
- Open Google Maps directions using the submitted coordinates or shelter address; bundled sample coordinates remain illustrative.

### 3. Shelter map
- Custom map-style PNG preview and a list of selectable destinations, using a separate zoomed route illustration in the destination detail flow.
- Each destination has a Route action and opens a Google Maps directions URL.
- The map artwork is illustrative, not a navigational map. Bundled sample coordinates are illustrative; community-submitted coordinates are not verified.

### 4. Evacuation requests
- Validated fields for name, phone, location, household size and support type.
- Saves a request to SQLite and reads saved requests back into the screen and recent activity.

### 5. Hazard reports
- Select hazard type and severity.
- Capture location and an observation description.
- Saves the report to SQLite and reads saved reports into the screen and recent activity.

### 6. Local sign-in and account creation
- On the opening screen, select **Create an account**, enter a name and email address, and set a password of at least six characters. Successful registration opens Home.
- Use **Sign in** with the registered email and password. Tap **Sign out** on Home to return to the sign-in screen.
- Account creation and sign-in work offline. All accounts share the device's shelter listings, check-ins, requests and reports.

### 7. Accessibility and language
- English/Sinhala toggle in the top bar; the selection is remembered.
- Easy Read toggle increases text size and touch-control dimensions; the selection is remembered.
- Interactive controls use clear labels/content descriptions and minimum target sizing of approximately 48 dp where practical.
- Colour is not the only way that availability or severity is communicated.
- Forms use persistent labels rather than relying only on hint text.
- Sinhala strings use Android's system Sinhala font fallback. Proper names and user-entered data remain in their original form.

## Technical overview

| Requirement | Implementation |
|---|---|
| Language | Java 17 |
| Android UI | AndroidX AppCompat, Material Components |
| Lists | RecyclerView + custom `ShelterAdapter` and `ActivityAdapter` |
| Local storage | SQLite through `ShelterSyncDb extends SQLiteOpenHelper` |
| Local sign-in | SQLite account store with salted password hashes and a session saved in SharedPreferences |
| Database tables | `shelter_checkins`, `evacuation_requests`, `incident_reports`, `local_shelters` |
| External API | Open-Meteo Forecast API (current weather) |
| External navigation | Google Maps universal Directions URL; no Maps API key required |
| Minimum SDK | API 24 |
| Compile/target SDK | 35 / 35 |
| Build plugin | Android Gradle Plugin 8.7.3 |

## Database read/write behaviour

- `saveCheckIn()` inserts into `shelter_checkins`; `getRecentActivity()` reads those records.
- `saveEvacuationRequest()` inserts a request; `getEvacuationRequests()` and `getRecentActivity()` read it.
- `saveIncidentReport()` inserts a report; `getIncidentReports()` and `getRecentActivity()` read it.
- `saveLocalShelter()` adds a shelter to `local_shelters`. `getLocalShelters()` loads those listings alongside the bundled examples.
- Listings, requests, reports and check-ins are saved to the same installation.

## API and map links

### Open-Meteo
The application makes a background-thread HTTP GET request to `https://api.open-meteo.com/v1/forecast` with current temperature, humidity, precipitation, wind speed and weather code for the configured Colombo sample coordinate. It parses JSON and updates the home-screen weather card on the main thread. The API does not require an API key for this academic use. API reference: https://open-meteo.com/en/docs

### Google Maps
The destination action uses the universal URL format:

`https://www.google.com/maps/dir/?api=1&destination=LAT%2CLON&travelmode=driving&dir_action=navigate`

Google Maps may open in the installed app or a browser. The link uses community-submitted coordinates when present or searches by the supplied address. Bundled sample locations are illustrative; community-provided locations are not independently verified. Google Maps URL documentation: https://developers.google.com/maps/documentation/urls/get-started

## Open in Android Studio

1. Extract `Shelter-Sync-Clean.zip`.
2. Open Android Studio and choose **Open**.
3. Select the `shelter-sync` directory containing `settings.gradle`.
4. Use JDK 17 and allow Android Studio to install/use Android SDK Platform 35.
5. Allow Gradle sync to finish. The included wrapper downloads Gradle 8.9 for Android Gradle Plugin 8.7.3. The first sync requires internet access.
6. Run the `app` configuration on an emulator or Android device. Internet access is required for the weather API and external map links.

7. Select **Create an account** on first launch. Use an email address for the local account and a password of at least six characters.

For submission, include the project, these run instructions and your group's completed individual contribution document in the group-number folder.

## Source acknowledgement

The initial Java Android project was generated with AI assistance and then revised and extended. The local account store and StudyFlow-style login were revised with ChatGPT (OpenAI). See the source comments in `MainActivity.java`, `LocalAccounts.java`, `ShelterSyncDb.java` and `WeatherClient.java`.
