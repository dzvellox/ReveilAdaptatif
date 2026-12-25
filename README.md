# Réveil adaptatif — UPplanning

Version personnelle 0.4.0, Android 8 (API 26) et plus. Application Android native, Java 17, sans compte ni serveur. Le calendrier et les réglages sont conservés dans le stockage privé de l'application. Aucun lien personnel n'est inclus dans ce projet.

## Interface V4

![Maquette de l’accueil et des cours avec un agenda fictif](Apercu_Reveil.png)

L’accueil affiche le prochain réveil et les sept prochains jours. Ouvre « Réglages et test du réveil » pour modifier ton agenda, tes délais et tes autorisations. Les réglages sont ouverts à la première utilisation. La page des cours indique le cours en cours et le suivant. La page des sonneries distingue le son sélectionné. Quand le réveil sonne, touche « Arrêter le réveil ».

## Compiler et installer

**Ce dossier contient le code source, pas un APK précompilé.** La compilation Android et les essais sur téléphone restent à effectuer.

### Compilation automatique sous Windows x64 (sans Android Studio)
Extraire le ZIP puis double-cliquer sur `Compiler_APK.bat`. Le script installe un JDK 17, Android SDK 35 et Gradle 8.9 dans `%LOCALAPPDATA%\ReveilAdaptatif-Build` via leurs sources officielles. Il demande d'accepter les licences du SDK Android. Il nécessite Internet et plusieurs Go disponibles. L'APK debug signé automatiquement par Gradle sera copié sous `ReveilAdaptatif.apk` à côté du script si la compilation réussit. Le script n'a pas été exécuté sous Windows dans cet environnement.

### Avec Android Studio (Windows, macOS, Linux)
1. Installer Android Studio avec Android SDK 35, Build Tools 35 et JDK 17. Installer Gradle 8.9 si Android Studio ne le fournit pas ; ce dossier ne contient pas le wrapper binaire Gradle.
2. Ouvrir le dossier `ReveilAdaptatif` (celui qui contient `settings.gradle`) dans Android Studio. Dans les paramètres Gradle, choisir une installation Gradle 8.9 et JDK 17. Attendre la synchronisation des dépendances.
3. Connecter un téléphone avec débogage USB ou un émulateur, puis cliquer sur Run. Pour créer un APK, utiliser Build > Generate App Bundles or APKs > Generate APKs (ou `gradle :app:assembleDebug` dans un terminal).
4. L'APK de test est dans `app/build/outputs/apk/debug/app-debug.apk`. Il peut être installé avec `adb install -r app/build/outputs/apk/debug/app-debug.apk`, ou transféré sur le téléphone. Autoriser temporairement l'installation depuis la source utilisée, si nécessaire.

### Sans Android Studio : GitHub Actions
Créer un dépôt GitHub privé, puis ajouter les fichiers de ce dossier (y compris `.github/workflows/android.yml`). Le workflow « Construire APK Android » lance le test Java et construit un APK debug avec JDK 17, SDK 35 et Gradle 8.9. Dans Actions > exécution réussie > Artifacts, télécharger `ReveilAdaptatif-APK`, décompresser puis transférer l'APK sur le téléphone. Ce workflow est fourni mais n'a pas été exécuté ici. Ne jamais déposer ton lien iCalendar dans le dépôt.

## Mise à jour depuis les versions précédentes

Compile ce dossier avec `Compiler_APK.bat` sur le même PC et le même compte Windows que la version précédente (afin de conserver la même signature debug). Installe le nouvel APK par-dessus l’ancien, sans désinstaller : le lien UPplanning et les réglages restent en place si les signatures correspondent. Si Android refuse la mise à jour pour signature différente, note d’abord le lien et les réglages avant toute désinstallation. Le code version est passé à 4.

### Nouveautés V3
- Nouvelle page « Mes sonneries » accessible depuis l’accueil : Classique (son original), Réveil doux, Carillon, Digital et Énergique. Quatre nouveaux sons originaux synthétisés, embarqués en WAV, sans téléchargement. Les sons peuvent être régénérés avec `python tools/generate_tones.py`.
- Chaque extrait peut être écouté et arrêté sans changer la sonnerie sélectionnée. L’extrait s’arrête en quittant la page ou au déclenchement d’un vrai réveil.
- Le choix est enregistré immédiatement dans le stockage privé ; les réveils déjà programmés et les tests utilisent ce choix au moment de sonner. En cas d’échec de lecture initiale du son choisi, le service tente la sonnerie Classique. Les vibrations et les boutons d’arrêt sont conservés.
- Tester les cinq sons, le retour à l’accueil, la persistance du choix après fermeture, puis le bouton de test à 15 secondes avec écran verrouillé. Les tests Android et la lecture réelle restent à valider.

### Nouveautés V2
- Grand bouton d’arrêt sur l’écran de sonnerie, action d’arrêt de secours dans la notification et bouton d’arrêt sur l’accueil. Les trois chemins coupent le son et les vibrations, puis arrêtent le service. Le bouton Retour sur l’écran de sonnerie arrête aussi le réveil. Les futurs réveils restent programmés.
- Nouvelle page « Mes cours du jour » avec intitulés, heures de début et de fin, salles si renseignées dans le flux ICS, navigation par date, état de synchronisation et actualisation manuelle. Elle fonctionne sur le dernier agenda enregistré sans réseau. Les événements annulés sont exclus.
- L’agenda continue à se synchroniser même si le réveil automatique est désactivé ; aucun réveil automatique n’est alors programmé.
- Tester le bouton d’arrêt depuis l’écran déverrouillé, la notification et l’écran verrouillé. Vérifier également qu’une autre alarme de test peut sonner ensuite et que les réveils futurs restent en place. Autoriser les notifications et l’affichage plein écran. Le comportement Android sur téléphone réel reste à vérifier.

## Configuration personnelle

1. Ouvrir [Iris / ENT](https://ent.univ-poitiers.fr/) puis UPplanning. Sélectionner le bon groupe, pas toute la promotion si les horaires diffèrent.
2. Dans Export Agenda, choisir iCalendar et générer l'URL. Choisir la période la plus longue proposée pour qu'elle couvre les prochains cours (au moins 14 jours, idéalement tout le semestre). [Tutoriel officiel](https://tuto.appli.univ-poitiers.fr/tutos/messagerie-collaborative-ajout-dun-calendrier-upplanning/).
3. Coller cette URL dans l'application. Les URL `webcal://` et `http://` sont converties en HTTPS, pour éviter de transmettre le lien en clair. Si HTTPS n'est pas disponible pour ce flux, la synchronisation échouera ; aucune ancienne alarme n'est effacée sur erreur.
4. Renseigner préparation, trajet et marge (45 + 20 + 10 min par défaut). Activer le commutateur, puis Enregistrer et synchroniser.
5. Autoriser les alarmes exactes, les notifications et l'affichage plein écran (si ces réglages sont proposés). Vérifier que le volume **Alarme** n'est pas à zéro, que le mode Ne pas déranger autorise les alarmes, et que la gestion de batterie du fabricant ne bloque pas l'application. Effectuer un test de 15 secondes, notamment écran verrouillé.
6. Contrôler le prochain réveil et sa concordance avec le planning universitaire. Pour les premières nuits, garder un réveil de secours indépendant.

## Fonctionnement

- Pour chaque journée de cours (fuseau Europe/Paris), retenir le premier événement horaire non annulé. Les événements sur la journée entière sont ignorés.
- Réveil = début du premier cours − préparation − trajet − marge. Exemple : 08 h 00 − 75 min = 06 h 45.
- Programmation avec `AlarmManager.setAlarmClock`, jusqu'à 14 journées à partir d'aujourd'hui, liste des 7 premières affichée. Les alarmes programmées n'ont pas besoin d'Internet pour sonner. La sonnerie intégrée choisie utilise le volume des alarmes et vibre ; arrêt via notification ou écran dédié, arrêt de secours après 10 minutes.
- Synchronisation de l'agenda via JobScheduler (intervalle demandé : 30 minutes, exécution réelle décidée par Android), et manuellement à la demande. Les horaires sont réévalués après synchronisation, les alarmes devenues inutiles sont supprimées. Aucun réveil si le flux valide ne contient aucun cours à cette date.
- Sur erreur HTTP, réseau, ou format détecté comme invalide, les alarmes déjà programmées sont conservées. Les réglages affichent la date de dernière synchronisation. Si l'URL change, l'ancien agenda est conservé jusqu'à la validation du nouveau.
- Après redémarrage, la restauration intervient lorsque le stockage utilisateur est accessible ; un téléphone éteint, forcé à l'arrêt, ou redémarré mais non déverrouillé peut ne pas sonner. Android peut aussi retarder les tâches de synchronisation.
- Le réveil appartient à l'application, pas à l'application Horloge du système. La V4 ne propose pas de report (snooze), d’import de sonnerie personnelle ni d’exception manuelle par jour. Pour arrêter la programmation automatique, désactiver le commutateur (effet immédiat).

## Limites / validation

- Pas de vrai lien UPplanning personnel fourni, donc la connexion réelle et le format du flux doivent être vérifiés. Le parseur vise les événements ADE explicites (`VEVENT`), supporte UTC et les fuseaux IANA, et refuse les calendriers avec des récurrences (`RRULE`, etc.) plutôt que de calculer des alarmes incorrectes. Il ne vérifie pas que la période exportée couvre effectivement le semestre. Les jours sans événement sont considérés sans cours ; un flux valide mais incomplet peut donc supprimer une alarme nécessaire. Vérifier la période exportée.
- Un changement trop proche de l'heure du réveil peut ne pas être récupéré à temps. Un cours ajouté après que son heure de réveil calculée est passée ne déclenche pas rétroactivement une sonnerie.
- La date de réveil est calculée dans le fuseau de Paris, même si le téléphone se trouve dans un autre fuseau.
- Tests unitaires Java exécutables par `bash tests/run.sh` avec JDK 17. La compilation Android, le réseau UPplanning, les notifications, le verrouillage, la sonnerie et la restauration n'ont pas été validés sur un appareil dans l'environnement de création.

Sources techniques :
- https://developer.android.com/develop/background-work/services/alarms
- https://developer.android.com/reference/android/app/job/JobScheduler
- https://developer.android.com/about/versions/14/changes/schedule-exact-alarms
