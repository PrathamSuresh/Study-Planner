# Daily Study Planner - EXPLAIN

Flow: NameActivity (launcher) -> MainActivity (day's slots) -> AddSlotActivity (add / edit). WheelFragment (Topic Roulette) opens on top of MainActivity.
Storage: Room database "slot_database" (table slot_table) holds every study slot. SharedPreferences file "planner" only holds small settings: name, remember, hideDone, darkMode, sortBy.
UI: Material 3 components (cards, outlined text fields, chips, MaterialSwitch, progress indicator, extended FAB). Same blue (#2563EB) in both modes: light = blue + white, dark = blue + black, toggled from a switch in the toolbar. Titles use the Poppins Bold font; app icon is an open book.

| Requirement | Where |
|---|---|
| Ask name on first launch, greet after (Remember me checkbox) | NameActivity + MainActivity tvHello |
| Add slot: subject, topic, priority, DatePicker, TimePicker | AddSlotActivity |
| Slots in time order, mark done with animation | SlotDao queries (ORDER BY), toggleDone() + res/anim/done_anim.xml |
| Switch hides completed, remembered | MainActivity swHide + SharedPreferences "hideDone" |
| Popup menu Edit / Delete / Postpone | MainActivity.showPopup() + res/menu/slot_popup.xml |
| Share plan to another app | Options menu "Share Plan" -> sharePlan() (implicit ACTION_SEND) |
| Own feature 2: Topic Roulette | "Spin" button on MainActivity -> WheelFragment with a spinning wheel (WheelView) of the day's topics |
| Own feature | Daily progress tracker: "Completed 2 of 5" + % + progress bar, < > day navigation with TODAY/TOMORROW tag |

---

## AndroidManifest.xml
- Registers 3 activities. NameActivity has MAIN + LAUNCHER intent-filter, so it opens first.
- Viva: "Every Activity must be declared in the manifest or the app crashes with ActivityNotFoundException."

## Light / dark mode (values/ vs values-night/)
- values/colors.xml = LIGHT palette: blue #2563EB, white cards, very light blue background.
- values-night/colors.xml = DARK palette, same colour names: same blue #2563EB, black background, near-black cards, light text.
- Layouts only use names like @color/primary, @color/card, @color/bg, so Android picks the right file automatically.
- values/themes.xml parent Theme.Material3.Light.NoActionBar; values-night/themes.xml parent Theme.Material3.Dark.NoActionBar.
- Switch: menu item itemDarkMode has app:actionLayout="@layout/menu_switch" + showAsAction="always", so a MaterialSwitch (moon thumb icon) sits in the toolbar.
- In onCreateOptionsMenu: menu.findItem(R.id.itemDarkMode).actionView -> findViewById(swDarkMode). On change: save "darkMode" in SharedPreferences and AppCompatDelegate.setDefaultNightMode(MODE_NIGHT_YES / MODE_NIGHT_NO). Android recreates the screen in the new colours.
- Smooth switch: root.animate().alpha(0f) fades the screen out (250 ms), withEndAction then calls setDefaultNightMode. The companion flag themeJustChanged tells the recreated MainActivity to start at alpha 0 and animate to 1 (400 ms).
- NameActivity applies the saved mode before super.onCreate, so the app opens in the last chosen mode.
- Screen-to-screen fade: theme item android:windowAnimationStyle = FadeAnimation (android fade_in / fade_out for open and close).
- Viva: "The -night resource qualifier: when night mode is on, Android loads values-night/ instead of values/."

## Menu styling (themes.xml + drawable/bg_popup.xml)
- AppPopupMenu / AppOverflowMenu styles give menus a rounded card-coloured background (bg_popup: 16dp corners, 1dp stroke) and 12dp shadow.
- AppPopupText = 16sp text in text_dark colour, so menus are readable in both modes.
- Toolbar uses app:popupTheme="@style/AppPopupOverlay" for the three-dots menu; the row menu uses androidx.appcompat.widget.PopupMenu so it picks up the theme's popupMenuStyle.

## Other resources
- bg_gradient.xml / bg_header.xml = gradient shapes from primary to primary_dark (header has rounded bottom corners).
- ic_*.xml = vector icons (add, back, share, more, chevrons, moon, book, close, spin, pointer).
- res/font/poppins_bold.ttf = font file; used with android:fontFamily="@font/poppins_bold" on the Study Planner title, greeting and roulette, and via the ToolbarTitle style (app:titleTextAppearance) on toolbars.
- App icon: mipmap-anydpi-v26/ic_launcher.xml is an adaptive icon = ic_launcher_background (solid blue) + ic_launcher_foreground (white book vector scaled into the 108dp canvas).
- Edge-to-edge: the app draws behind the status bar, so we read the system bar insets with ViewCompat.setOnApplyWindowInsetsListener and add that much padding.

## Gradle (libs.versions.toml, build.gradle.kts, app/build.gradle.kts)
- Versions: room 2.8.4, ksp 2.3.15, lifecycle 2.10.0 (AGP 9.4.1 with built-in Kotlin).
- Root: alias(libs.plugins.ksp) apply false. App: alias(libs.plugins.ksp).
- App deps: room-runtime, room-ktx, ksp(room-compiler), lifecycle-runtime-ktx. RecyclerView and Fragment come in through material / appcompat.
- Viva: "KSP runs the Room compiler at build time; it generates the code that implements our Dao and Database."

## Slot.kt (Entity)
- @Entity(tableName = "slot_table") data class. Columns: id, subject, topic, priority, date ("yyyy-MM-dd"), time ("HH:mm"), done.
- @PrimaryKey(autoGenerate = true) val id: Long = 0 -> Room gives each new slot the next id.
- Fields are val; to change a slot we use copy(), e.g. slot.copy(done = true).
- Viva: "Date and time are zero-padded text, so ORDER BY time gives time order."

## SlotDao.kt (Dao)
- @Insert insert, @Update update, @Delete delete (match the row by primary key).
- @Query getSlotsForDate: WHERE date = :date ORDER BY time ASC -> the day's slots in time order.
- @Query getSlotsForDateByPriority: ORDER BY CASE priority WHEN 'High' THEN 1 WHEN 'Medium' THEN 2 ELSE 3 END, time. CASE turns the text into a number so High sorts first; ties sorted by time.
- @Query getSlotById(id) -> used by the Edit screen.
- All are suspend functions, so they must be called inside a coroutine (lifecycleScope.launch) and never block the UI thread.

## SlotDatabase.kt (Database)
- @Database(entities = [Slot::class], version = 1, exportSchema = false), abstract class extends RoomDatabase, abstract fun slotDao().
- companion object getDatabase(): singleton with @Volatile INSTANCE + synchronized, built with Room.databaseBuilder(applicationContext, SlotDatabase::class.java, "slot_database").
- Viva: "Singleton so the whole app shares one database connection; synchronized stops two threads creating two copies."

## NameActivity.kt + activity_name.xml
- Gradient screen, book icon, white card with outlined name field, "Remember me on this device" checkbox, Let's Start button. Title slides in, card slides up (slide_in / slide_up anims).
- onCreate: applies saved dark mode, then if getBoolean("remember", false) is true AND a name is saved -> skip the form, open MainActivity directly.
- On button click: empty name -> Toast. If cbRemember.isChecked -> putString("name") + putBoolean("remember", true). Else -> remove("name") + putBoolean("remember", false), so next launch asks again.
- Always opens MainActivity with an explicit Intent + putExtra("name", name), then finish() so Back doesn't return here.
- Viva: "The checkbox decides whether the name is written to SharedPreferences. SharedPreferences survives app restarts, so next launch we check the remember flag first."

## MainActivity.kt + activity_main.xml
- Layout: gradient header (MaterialToolbar + greeting + white progress card), "Study slots" row with Spin button and MaterialSwitch, RecyclerView, empty-state text, ExtendedFloatingActionButton "Add Slot", FragmentContainerView for the roulette.
- setSupportActionBar(toolbar) makes the toolbar act as the action bar, so the options menu appears there.
- dao = SlotDatabase.getDatabase(this).slotDao() in onCreate.
- tvHello: "Hello, name!" from getStringExtra("name"), animated with slide_in.
- cal (Calendar) = the day on screen. Chevron buttons do cal.add(DAY_OF_MONTH, -1 / +1) then refresh(). Tag shows TODAY / TOMORROW / YESTERDAY.
- refresh(): lifecycleScope.launch { try { getSlotsForDateByPriority or getSlotsForDate depending on "sortBy" } catch }, sets progress text, % and LinearProgressIndicator (setProgressCompat animates it), applies Switch filter, adapter.update(), empty state.
- onResume() calls refresh(), so the list updates after coming back from Add/Edit.
- Switch: isChecked loaded from "hideDone"; setOnCheckedChangeListener { _, isChecked -> putBoolean + refresh }.
- FAB shrinks to an icon when scrolling down (RecyclerView.OnScrollListener, shrink()/extend()).
- Empty state: if no slots, show "No slots yet"; if all hidden by the switch, show "All done".
- toggleDone(): when ticked, loads done_anim, setAnimationListener, row.startAnimation(anim); onAnimationEnd calls setDone -> dao.update(slot.copy(done = true)). Unticking saves directly.
- showPopup(): PopupMenu(this, anchor), inflate slot_popup, when(itemId): Edit -> Intent with putExtra("id"), Delete -> confirmDelete(), Postpone -> postpone().
- confirmDelete(): AlertDialog.Builder with positive "Delete" (dao.delete(slot)) and negative "Cancel", setCancelable(false).
- postpone(): parse date to Calendar, add 1 day, dao.update(slot.copy(date = newDate, done = false)).
- Options menu: onCreateOptionsMenu inflates main_menu, ticks the saved sort, wires the dark mode switch. onOptionsItemSelected handles Share (icon) / Go to Today / Sort by Priority / Sort by Time / Change Name (clears name + remember flag).
- Sort: <group android:checkableBehavior="single"> makes the two sort items radio buttons. Choice saved as "sortBy" (default "priority").
- sharePlan(): builds text with StringBuilder, Intent(ACTION_SEND), type "text/plain", EXTRA_TEXT, Intent.createChooser.
- Viva: "Explicit intent names the target class (MainActivity::class.java). Implicit intent only names an action (ACTION_SEND) and Android shows apps that can handle it."

## SlotAdapter.kt + item_slot.xml
- RecyclerView adapter. Each row is a MaterialCardView: coloured priority strip on the left, time, subject (bold), topic, priority label, CheckBox, and a ⋮ ImageButton.
- Priority colours from colors.xml: High red, Medium amber, Low grey (ContextCompat.getColor).
- Done slot: card alpha 0.55 + strike-through subject (paintFlags).
- setOnCheckedChangeListener(null) before setting isChecked: rows are recycled, so without this the old listener would fire wrongly.
- Two lambdas from MainActivity: onToggle (checkbox) and onMore (⋮ opens popup).
- Viva: "RecyclerView reuses row views that scroll off screen; ViewHolder caches the findViewById results; LinearLayoutManager stacks rows vertically."

## AddSlotActivity.kt + activity_add_slot.xml
- MaterialToolbar with back arrow (setNavigationOnClickListener { finish() }). Three white cards: Details, Date, Time. Save button pinned at the bottom.
- Subject = MaterialAutoCompleteTextView inside an outlined TextInputLayout, ArrayAdapter(simple_dropdown_item_1line), threshold 1.
- Priority = ChipGroup with singleSelection + selectionRequired (High / Medium / Low). Read with checkedChipId, set with check(id).
- DatePicker spinner mode; month is 0-based, so +1 when saving and -1 in updateDate(). TimePicker in clock mode (tap hour on the dial, then minute), 24-hour via setIs24HourView(true), read hour / minute.
- Same screen for Add and Edit: getLongExtra("id", -1). -1 = add new. Otherwise dao.getSlotById(id) in a coroutine, store it in editingSlot and prefill the form.
- Save: empty subject/topic -> Toast. New -> dao.insert(Slot(...)); edit -> dao.update(editingSlot.copy(...)). Then finish() returns to MainActivity.

## Topic Roulette: WheelFragment.kt + fragment_wheel.xml + WheelView.kt
- MainActivity "Spin" button (tonal MaterialButton next to "Study slots") opens WheelFragment:
  supportFragmentManager.beginTransaction().setCustomAnimations(...).replace(R.id.fragmentContainer, fragment).addToBackStack(null).commit()
- The date on screen is passed with fragment.arguments = Bundle().putString("date", ...); the fragment reads arguments?.getString("date").
- activity_main.xml has a FragmentContainerView (id fragmentContainer) as the last child of the root, with elevation 16dp so it covers the FAB too. Empty = invisible and lets taps through.
- fragment_wheel.xml root is clickable/focusable so taps don't reach the list underneath. Close (X) -> parentFragmentManager.popBackStack(); the phone Back button also works because of addToBackStack.
- onCreateView inflates the layout; onViewCreated finds views, loads slots with viewLifecycleOwner.lifecycleScope.launch { dao.getSlotsForDate(date) }. Uses topics not done yet; if all done, uses all of them.
- WheelView = custom View. Android creates the object when fragment_wheel.xml is inflated (constructor takes Context + AttributeSet). onMeasure makes it square. onDraw: for each topic canvas.drawArc a slice (360 / n degrees, slice 0 starts at the top), then canvas.rotate to the slice middle and drawText the topic. setItems() + invalidate() redraws.
- Spin: wheel.animate().rotation(current + 5 full turns + random 0-359).setDuration(4000).setInterpolator(DecelerateInterpolator(2f)) -> fast start, slow stop. withEndAction runs when it stops.
- indexAtPointer(): pointer is at the top; after rotating the view clockwise by R degrees, the slice under it is ((360 - R % 360) % 360) / sliceAngle.
- Result card shows "Study now: topic / subject | priority" and slides up (slide_up anim). Button becomes SPIN AGAIN.
- Viva: "A Fragment is a reusable part of a screen with its own layout and lifecycle, living inside an Activity. replace() swaps it into the container; addToBackStack lets Back remove it."

## res/anim/done_anim.xml, slide_in.xml, slide_up.xml
- Tween animations: done_anim = alpha 1->0 + slide right (600 ms). slide_in = fade in + drop from top (700 ms). slide_up = fade in + rise from below.
- Loaded with AnimationUtils.loadAnimation(this, R.anim.x) and started with view.startAnimation(anim).

## res/menu/main_menu.xml, slot_popup.xml
- main_menu = options menu: dark mode switch (actionLayout), Share Plan icon (showAsAction="ifRoom"), Go to Today, Sort by Priority / Sort by Time (single-choice group), Change Name.
- slot_popup = popup menu items Edit, Delete, Postpone to Tomorrow.

---

## Likely "small change" questions
- Add an "Urgent" priority: activity_add_slot.xml add a Chip id chipUrgent; AddSlotActivity when(checkedChipId) add R.id.chipUrgent -> "Urgent"; SlotAdapter colour for it.
- Show done slots in green: SlotAdapter.onBindViewHolder, inside if (slot.done) add holder.tvSubject.setTextColor(Color.GREEN).
- Change the blue: primary in both values/colors.xml and values-night/colors.xml.
- Make time the default sort: MainActivity, change both sp.getString("sortBy", "priority") defaults to "time".
- Different title font: put a .ttf in res/font (lowercase name) and change @font/poppins_bold.
- Slower animation: done_anim.xml -> android:duration="1200".
- Postpone by a week: MainActivity.postpone() -> c.add(Calendar.DAY_OF_MONTH, 7).
- Add a new subject suggestion: AddSlotActivity subjects array.
- 12-hour clock: AddSlotActivity setIs24HourView(false).
- Share to WhatsApp only: in sharePlan() add i.setPackage("com.whatsapp").

## Concept quick answers
- Activity lifecycle: onCreate -> onStart -> onResume -> onPause -> onStop -> onDestroy. We refresh in onResume.
- commit() vs apply(): commit is synchronous and returns boolean; apply is asynchronous.
- Popup vs Context vs Options menu: options = top bar of activity; context = long-press on a registered view; popup = anchored to any view, shown on click.
- Fragment lifecycle: onAttach -> onCreate -> onCreateView -> onViewCreated -> onStart -> onResume ... onDestroyView -> onDestroy -> onDetach.
- Change spin length: WheelFragment setDuration(4000) / number of turns 360f * 5.
- Options vs popup menu in our app: options menu = toolbar (dark switch, share, sort, change name); popup menu = ⋮ on each slot (edit, delete, postpone).
- Room vs SharedPreferences: Room = SQLite tables for structured lists of records (our slots); SharedPreferences = small key-value settings (name, switch state).
- Room's 3 parts: Entity (table), Dao (queries), Database (holder + singleton).
- Why lifecycleScope: coroutine tied to the Activity; cancelled automatically when the Activity is destroyed.
