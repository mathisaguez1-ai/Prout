# Vélo

Application Android native pour enregistrer un tour de vélo.

## Fonctionnalités

- Bouton circulaire **Démarrer / Terminer** pour chaque session.
- Suivi GPS avec service en arrière-plan et notification.
- Tracé du parcours dessiné dans l’application, sans carte externe ni clé API.
- Durée, distance en kilomètres et vitesse moyenne en km/h.
- Archivage local des tours terminés dans l’écran **Historique**.
- Totaux mensuels et annuels de la durée et de la distance.
- Filtrage des points GPS dont la précision est supérieure à 50 mètres.

## Compilation

Ouvrir le projet dans Android Studio avec un SDK Android 35, ou lancer :

```bash
./gradlew testDebugUnitTest assembleDebug
```

L’APK de debug est généré dans `app/build/outputs/apk/debug/app-debug.apk`.

## Utilisation

Installer l’APK sur un téléphone Android 8.0 ou supérieur, accepter l’autorisation de position, puis appuyer sur **Démarrer** avant le tour et sur **Terminer** à son arrivée. Le suivi continue lorsque l’écran est verrouillé ou lors d’une rotation grâce au service démarré en arrière-plan. Les tours terminés sont archivés automatiquement et consultables via **Historique**.
