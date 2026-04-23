# Plant Your Day

Plant Your Day és una agenda visual interactiva i gamificada dissenyada per facilitar les rutines diàries i promoure l'autonomia i el benestar de les persones amb Trastorn de l'Espectre Autista (TEA).

L'aplicació utilitza pictogrames i un sistema de recompenses basat en un jardí virtual per mantenir els usuaris motivats mentre segueixen les seves tasques diàries.

## Característiques principals

### Experiència d'usuari (Alumne/Usuari)
- **Agenda visual interactiva:** Una visió clara i cronològica de les tasques diàries amb pictogrames associats.
- **Desglossament de tasques:** Cada activitat es pot dividir en passos més petits i manejables per reduir l'ansietat i millorar la consecució de les tasques.
- **Progrés gamificat (Vista del jardí):** A mesura que els usuaris completen les seves rutines diàries, desbloquegen i fan créixer diferents tipus de flors en un jardí virtual. Aquest retorn visual serveix com a reforç positiu i un indicador clar dels èxits diaris.
- **Navegació simplificada:** Interfície d'usuari d'alt contrast i disseny intuïtiu pensat per a l'accessibilitat.
- **Vista adaptativa:** Suport per a orientació horitzontal i diverses ajudes visuals.

### Gestió de tutors (Tutor/Pare o Mare)
- **Supervisió d'alumnes:** Gestió de múltiples alumnes i les seves agendes individuals.
- **Editor d'agendes:** Creació i personalització de rutines diàries utilitzant una biblioteca de pictogrames.
- **Integració amb ARASAAC:** Cerca directa i integració del catàleg de pictogrames d'ARASAAC.
- **Plantilles:** Deseu agendes o seqüències de passos utilitzades freqüentment com a plantilles per a una assignació ràpida.
- **Estadístiques visuals:** Seguiment del progrés a través de taxes de finalització i registres d'activitat.
- **Sincronització remota:** Les activitats es poden gestionar i desar en un servidor centralitzat.

### Control administratiu (Administrador)
- **Gestió d'usuaris:** Creació i gestió de comptes per a tutors i alumnes.
- **Assignació:** Vinculació dels alumnes amb els seus respectius tutors.
- **Personalització d'avatars:** Gestió de les fotos de perfil i la informació bàsica dels usuaris.

## Pila tecnològica

- **Llenguatge:** Kotlin
- **Framework d'interfície:** Jetpack Compose amb Material 3
- **Xarxa:** Retrofit i OkHttp per a la comunicació amb l'API REST
- **Base de dades:** Room per a l'emmagatzematge en memòria cau de dades (offline-first) i persistència
- **Càrrega d'imatges:** Coil per a la renderització asíncrona d'imatges i pictogrames
- **Persistència:** DataStore per a la gestió segura de sessions i tokens
- **Multimèdia:** Media3 ExoPlayer per a instruccions en vídeo
- **Localització:** Suport multiidioma (català, espanyol, anglès)

## Estructura del projecte

- `app/src/main/java/cat/oscar/plantyourday/data`: Models de dades, entitats de Room i repositoris.
- `app/src/main/java/cat/oscar/plantyourday/network`: Clients de l'API, interceptors i configuració de xarxa.
- `app/src/main/java/cat/oscar/plantyourday/ui`: Components de la interfície d'usuari, pantalles i ViewModels.
- `app/src/main/java/cat/oscar/plantyourday/utils`: Classes auxiliars, funcions d'extensió i utilitats d'interfície.
- `app/src/main/res`: Recursos de l'aplicació, incloent-hi cadenes de text traduïdes, colors i definicions de temes.
- `img/`: Captures de pantalla i documentació visual.

## Configuració i requisits

- **Android Studio:** Es recomana la versió Iguana (2023.2.1) o superior.
- **Android SDK:** API mínima 24 (Android 7.0), API objectiu 36 (Android 15).
- **Servidor Backend:** L'aplicació espera una API de backend en funcionament a l'adreça configurada (per defecte: [http://172.16.242.154:8000/](http://172.16.242.154:8000/)).

Per compilar el projecte:
1. Cloneu el repositori.
2. Obriu el projecte a Android Studio.
3. Sincronitzeu els projectes de Gradle.
4. Executeu l'aplicació en un emulador o dispositiu físic.

## Idiomes

L'aplicació està traduïda als idiomes següents:
- Català (Per defecte)
- Espanyol
- Anglès

## Llicència

Copyright 2026 Plant Your Day. Tots els drets reservats.