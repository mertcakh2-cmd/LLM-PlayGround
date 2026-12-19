# LLM PlayGround 2.0

A Kotlin + Jetpack Compose Android app for discovering public language models.

## Features
- Live public model catalog from the Hugging Face model API.
- Search, popularity sorting, and model detail cards.
- Publisher brand marks loaded from Simple Icons (with a graceful fallback).
- Saved model collection stored locally.
- Animated welcome screen and animated destination transitions.
- Modular Compose screens and reusable UI components.
- No API key is required to browse the public catalog.

## Important distinction
This app fetches **model metadata**, not multi-gigabyte model weight files, and it does not run inference locally. Model cards may have different licenses, access restrictions, hardware requirements, and runtime support. Browsing metadata is public; downloading or running a model is a separate workflow.

## Build
- Android Studio with JDK 17
- Android SDK 36
- Gradle 8.13

```bash
./gradlew :app:assembleDebug
```

## Data sources
- Hugging Face public model API: `https://huggingface.co/api/models`
- Publisher icons: `https://cdn.simpleicons.org/`

## Package
`com.mertcakh.llmplayground`
