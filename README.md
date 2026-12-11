# Study Planner

A daily study planner for Android. Students preparing for exams schedule study slots for each day, tick them off as they finish, and keep track of their progress.

Built for the Mobile Application Development CIE-2 "AppSprint" codeathon at B.M.S. College of Engineering, Bengaluru (Dept. of CSE - Data Science).

## Features

- **Welcome screen** - asks for your name, with a "Remember me" option to skip it on the next launch
- **Daily plan** - study slots for the selected day, with previous / next day navigation
- **Add and edit slots** - subject (with suggestions), topic, priority (High / Medium / Low), date and time
- **Mark as done** - tick a slot to complete it, with an animation
- **Hide completed** - a switch that hides finished slots and remembers your choice
- **Slot options** - Edit, Delete (with confirmation) and Postpone to Tomorrow from each slot's menu
- **Sort** - by priority or by time
- **Share plan** - send the day's plan to any app (WhatsApp, Gmail, ...)
- **Progress tracker** - "Completed X of Y" with a percentage and progress bar
- **Topic Roulette** - a spinning wheel of the day's pending topics that picks what to study next
- **Light / dark mode** - blue and white, or blue and black, with a smooth fade between them

## Tech stack

- Kotlin + XML layouts
- Material 3 components
- Room database for study slots
- SharedPreferences for settings (name, theme, sort, hide completed)
- RecyclerView, Fragments, Intents, PopupMenu, AlertDialog, tween animations, custom View (roulette wheel)

## Project structure

```
app/src/main/
  java/com/example/batch_18_cie/
    NameActivity.kt        Welcome screen (name + remember me)
    MainActivity.kt        Daily plan, menus, progress, sorting, dark mode
    AddSlotActivity.kt     Add / edit a study slot
    SlotAdapter.kt         RecyclerView adapter for slot cards
    WheelFragment.kt       Topic Roulette screen
    WheelView.kt           Custom view that draws the wheel
    Slot.kt                Room entity
    SlotDao.kt             Room queries
    SlotDatabase.kt        Room database
  res/
    layout/                Screen and row layouts
    menu/                  Options menu and slot popup menu
    anim/                  Tween animations
    values/, values-night/ Light and dark colours and themes
```

A full file-by-file explanation is in [EXPLAIN.md](EXPLAIN.md).

## How to run

1. Clone the repo, or in Android Studio use **File > New > Project from Version Control** with this repo's link.
2. Open the project and let Gradle sync (needs internet the first time).
3. Run on an emulator or a phone with Android 8.0 or newer.

Requirements: Android Studio with AGP 9.4.1 support, Gradle 9.6.0, compile SDK 37, min SDK 26.

## Team

- Pratham S
- Muhammed Vaseem Pallickal
- Shashank Meti
