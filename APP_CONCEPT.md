# Hero Dossier – HTBAH Character App

Planning document prepared jointly on 22 December 2026. The scope was agreed with the user, and some design decisions were still open.

## Product concept

A native Android app for creating characters for How to be a Hero, applying the rules while allocating points, and managing characters during play. The app should be accessible to newcomers and accommodate custom skills, settings and character ideas.

D&D Beyond provides a reference for the guided creation process, visual selection cards, contextual assistance, name and portrait selection, and the digital character sheet. Hero Dossier has its own visual style suitable for different settings.

## Agreed scope for version 1

- Guided character creation covering the calculations and the optional advantages and disadvantages module.
- Character design with a locally imported portrait, appearance, identity, personality and backstory.
- Interactive digital character sheet with hit points, inspiration points, tappable checks and inventory.
- Integrated digital dice for skill checks, aptitude checks, free rolls, initiative and damage.
- Compact offline rules reference with contextual explanations and links to the full rulebook.
- Printable A4 PDF character sheet.
- Complete local storage, including imported images, and a portable character import and export format. Core features are available offline.

Campaign management was an open option for version 1. The proposal is a small local campaign manager for a name, setting, description, assigned characters and session notes. Multiplayer synchronization, game master accounts and sharing can be planned later if needed.

## App structure

| Screen | Purpose |
| --- | --- |
| My characters | View characters with their portrait, name, profession and setting, resume drafts, create and duplicate characters |
| Create character | Step-by-step creation with intermediate saving and optional templates |
| Character sheet | View personality, aptitudes, skills, hit points, inspiration points and inventory |
| Edit character | Change points, background, portrait, equipment and agreed special rules |
| Rulebook | Searchable quick rules, contextual explanations and links to the full rulebook |
| Dice | Perform free rolls, view recent roll history and rerolls |
| Campaigns (optional) | Create local campaigns, assign characters and manage session notes |

### Guided character creation

1. **Concept** — Setting, profession or role, and initial character idea. Free entry or optional archetypes for inspiration.
2. **Identity and appearance** — Name, age, gender, build, religion, marital status, portrait and physical description. Optional suggestions for names and backgrounds.
3. **Backstory** — Origin, motivation, goals, relationships, personality and secrets as optional free-text fields.
4. **Skills** — Search, choose suggested skills or create your own, then assign each to an aptitude. Allocate the shared starting budget across Action, Knowledge and Social. Calculate aptitude bonuses and inspiration points live. Changing one skill can affect the values of all skills in the same aptitude.
5. **Advantages and disadvantages** — Optional rules module. Freely defined disadvantages with an aptitude group, negative value and situational trigger or narrative effect. Custom advantages can be agreed independently or linked to a particular disadvantage as compensation. Additional skill points and hit points automatically adjust the budget and maximum after agreement. Equipment, money and special rules can be recorded in free text. Custom traits are also supported, with no more than two active traits. Show the effects of budget changes immediately.
6. **Equipment** — Freely record inventory, money, weapons and items. Specify weapon damage using the appropriate dice formula. Suggested values can be adapted to the setting.
7. **Review and finish** — Review the profile and statistics together, display outstanding points and rule conflicts, and open the saved character sheet. The character can immediately be played, exported or optionally assigned to a campaign.

Each step includes expandable contextual help with brief examples. During skill allocation, the help explains aptitude bonuses, rounding, inspiration points and limits. It also suggests skills suited to the chosen role and aptitude group. Suggestions can be added with an adjustable starting value when the budget permits. Base points can be entered precisely or adjusted in increments. Each step remains accessible, and current progress is visible. Drafts can be saved and resumed at any time. Optional steps can be skipped. A draft can be incomplete. Finalizing requires the mandatory information and the selected rule conditions to be satisfied.

### Example point allocation

- 400 starting points, distributed as 130 Action, 150 Knowledge and 120 Social.
- Action yields an aptitude of 13 and 1 inspiration point.
- Knowledge yields an aptitude of 15 and 2 inspiration points.
- Social yields an aptitude of 12 and 1 inspiration point.
- A skill with 60 invested Action points reaches a final value of 73.
- If the 130 Action points were allocated differently, a skill with 90 points would reach 103. The app shows the conflict and allows surplus points to be reassigned.

While editing, the Android interface displays the remaining budget and both the invested and calculated points for each skill.

## Rules model

| Rule | Implementation | PDF page |
| --- | --- | --- |
| Starting budget | 400 skill points by default. Variations are recorded as adjustments agreed with the game master. | 18, 21 |
| Aptitudes | Action, Knowledge and Social. Every skill belongs to one group. | 9–14 |
| Aptitude value | Total invested skill points in the group divided by ten, rounded to the nearest integer with halves rounded up. | 9–10, 21 |
| Inspiration points (IP) | Aptitude value divided by ten, rounded to the nearest integer with halves rounded up. Maximum and remaining points per group. | 16, 21 |
| Skill value | Invested points plus aptitude value. Players may waive the bonus for individual skills. | 14, 21–22 |
| Limits | More than zero invested points and final skill values of no more than 100. Show and allow players to resolve rule conflicts. | 21–22 |
| Disadvantage | Negative value in its group, with no effect on aptitude calculation or skill bonuses. Compensation is agreed with the game master. Custom advantages can be linked to a specific disadvantage. | 18 |
| Traits | Optional, freely defined, with a maximum of two. May have explicit rule effects or situational characteristics. | 18–20 |
| Hit points (HP) | Default maximum of 100. Current HP is tracked separately. Falling below 10 HP or losing more than 60 HP from one attack causes unconsciousness. A character dies at zero HP. | 15 |
| Check | D100 against a skill or aptitude value with a situational bonus or penalty. Critical ranges are calculated from the probabilities of success and failure. 1 and 100 are always critical. | 8, 25 |
| Spending IP | Reroll in the same aptitude after an ordinary failure. Record expenditure and replenish points at the beginning of a new adventure or session. | 16–17 |
| Initiative | D10 plus Action, rolled anew for each combat. | 26–27 |
| Damage | Weapons can use D10 dice and a fixed bonus. A critical weapon hit doubles the calculated damage. | 28–29 |

The critical roll boundaries required an explicit implementation decision. The example on p. 25 includes outcomes 97 through 100 in the final 3% range, which represents four die faces. The text also does not specify how fractional 10% boundaries should be rounded. The chosen rule interpretation should be documented.

Some example traits have quantifiable effects, such as a skill cap of 50 and additional IP for the know-it-all trait. These effects can be included in calculations. Situational effects, such as a specific initiative penalty for leathery skin or recovery from unconsciousness, depend on the game master. The character sheet should record such decisions and allow player input. Individual starting budgets and optional modules must be preserved when a character is reopened.

## Digital character sheet

- Header with portrait, name, profession, setting and current condition.
- Hit points with damage, healing and undo for recent changes.
- Three aptitude groups showing their values, available inspiration points and directly tappable skills.
- D100 checks against the skill or aptitude value, optional modifiers, outcomes and IP rerolls when permitted.
- Equipment, item quantities and notes, plus custom weapons with a name, linked attack skill or aptitude, number of D10 dice and fixed damage bonus or penalty. Launch attack and damage rolls directly from inventory and proceed to calculating damage after a successful attack. Critical hits double the calculated damage.
- Character profile, appearance, background, traits and disadvantages.
- Portable character data including the portrait, plus a clean A4 character sheet based on the fields of the standard HTBAH sheet on p. 31. Additional skills and notes appear on subsequent pages as needed.

## Integrated quick rules

A self-contained offline reference explains the most important rules in original wording and through short examples. Chapters can be accessed through a search field and a compact topic overview.

| Topic | Contents |
| --- | --- |
| Quick start | Tabletop role-playing, the game master and players, required dice |
| Character creation | 400 starting points, aptitudes, skill values and rounding |
| Dice and checks | D100 mechanic, skill and aptitude checks, modifiers and critical outcomes |
| Inspiration points | Calculation, use, reroll limitations and replenishment |
| Hit points | Hit points, damage, unconsciousness and death |
| Advantages and disadvantages | Optional module, disadvantages, traits and agreements with the game master |
| Combat | Initiative, surprise, attack, parry, damage and suggested weapon values |

Each chapter links to the relevant section and page of the PDF edition. Small help icons in the editor and character sheet go directly to the relevant quick-rule chapter. A rule version identifier and a link to the HTBAH wiki facilitate further reading and future updates.

## Digital dice

- **Direct skill check** — Tapping the final skill value opens a roll dialog showing the skill and target. Players may enter an optional modifier supplied by the game master and roll a D100.
- **Direct aptitude check** — Tap Action, Knowledge or Social to roll a D100 against the aptitude value, for example when attempting an untrained action.
- **Result** — Clearly display the die roll, target and modifier. Distinguish success, failure, critical success and critical failure through labels, colours and icons.
- **Inspiration** — After an ordinary failure with an available IP in the relevant aptitude, offer a reroll. The spent point and both outcomes remain visible in the history.
- **Initiative** — D10 plus the current Action value. Display the die and total.
- **Attack, parry and damage** — Roll attacks or parries against the appropriate skill or aptitude. Weapons are created and edited in inventory. Each damage profile includes a number of D10 dice, a fixed modifier and the associated attack skill or aptitude. Attack rolls use the current final value. A critical attack can double calculated damage. After a successful attack, the app offers a damage roll using the saved formula and automatically carries over a critical hit. An independent damage roll is also possible. The game master determines its actual effect.
- **Free dice** — Select D6, D10, D20 and D100, combine multiple dice and a fixed modifier, and display individual results and the total. Free rolls are independent of character values.
- **History** — Store the time, roll type, skill, modifier, outcome and IP expenditure locally where relevant. Dice animation can be brief or skipped.

For example, 43 invested Climbing points plus an aptitude of 12 yield a target of 55. A difficulty penalty of 10 reduces the target to 45. A roll of 31 succeeds. After an ordinary failure, an available Action inspiration point may be spent on a reroll.

## Visual design

The proposal is a modern, restrained interface in the style of an illustrated role-playing dossier, with large portraits, clear statistics, legible typography and a separate colour for Action, Knowledge and Social. The central design works for historical, modern, fantasy and futuristic settings. Light and dark themes are possible.

| Character overview | Point allocation | Character sheet |
| --- | --- | --- |
| Character cards with portrait, name, profession and setting, plus a prominent New character action | Persistent remaining budget, cards for the three aptitude groups, input, bonus and final value per skill, plus Add skill | Portrait and compact status at the top, prominent HP and IP, tappable skills, tabs for game statistics, equipment and backstory |

Bottom navigation provides Characters, Dice and Campaigns. Characters returns to the list or the open sheet, preserving the selected tab, aptitude group and scroll position. Back from a sheet returns to the list. The info icon opens the quick rules beside Settings on the list and beside Export on the sheet. In editing mode the bottom bar gives way to step navigation with Back, progress and Next.

Calculations remain understandable while editing. Help and rule references appear when needed in dialogs or detail views. The portrait and essential character statistics provide continuity throughout creation and play.

### Initial visual design

The original working title was **Heldenakte**, now **Hero Dossier**. The design combines a warm illustrated role-playing dossier with the navigation structure of an Android app. Green marks primary actions, while Action uses a warm copper tone, Knowledge uses blue and Social uses purple. Text and icons accompany the colours. The interface uses clear sans-serif controls, serif display headings and rounded cards. The light and dark themes should maintain the same information hierarchy.

The initial interactive mockups demonstrate thirteen screens covering the character overview, concept, identity and appearance, backstory, skills, advantages and disadvantages, inventory, completion, character sheet, dice, quick rules, campaigns and export. A sample character demonstrates the point calculations, hit points, inspiration points and a skill check with a modifier. The PDF, data exchange and campaign actions served as interaction previews. The working title, palette and relative prominence of portraits and statistics were open for further design iterations.

## Technical proposal

Native Android development in Kotlin and Jetpack Compose, with Material 3 as the foundation for a custom interface. UI-independent Kotlin rule logic calculates all derived values. The implemented initial version stores characters, drafts, skills, inventory and game state in an atomically written, versioned JSON file in private app storage. Images are imported through the Android document picker and stored locally in compressed form. A portable JSON package with schema and rule version identifiers and an embedded portrait supports lossless data exchange. Android's document picker and sharing functionality enable export and import. PDF provides a printable format.

The data model covers a character, the three aptitudes, custom skills (invested points, aptitude, and bonus option), traits, disadvantages, agreed rule changes, portrait, inventory and current game statistics. Aptitudes, skill values and maximum IP are derived. Remaining IP and current HP are stored.

Further rules modules can be added later. Tests should especially cover rounding, the point budget, indirect effects of bonus calculations, IP consumption and critical roll boundaries.

## Development plan

1. **Interaction concept and prototype** — Visually design the character overview, creation process, character design and sheet with sample data. Check the workflow on an Android smartphone in portrait orientation.
2. **Rules engine and storage** — Data model, atomic local storage, calculations, limits, rule versioning, tests and local drafts.
3. **Character editor** — Concept, identity, portrait import, background, custom skills, advantages and disadvantages, inventory and final validation.
4. **Character sheet and dice** — HP, IP, direct D100 checks, free rolls, initiative, damage, history and undo.
5. **Quick rules** — Offline rule overview with search and contextual links from the editor and character sheet. Document sources and rule version.
6. **Data exchange** — Portable character package including the portrait, PDF export, restoration and validation of imported data. Test print quality and the presentation of lengthy character data.
7. **Optional campaign module** — Campaign overview, character assignments and session notes. Decide the scope jointly.
8. **Version 1** — Verify the complete setup and offline operation of one or more characters on an actual Android device and in an emulator.

## Acceptance criteria for version 1

- New players can create a complete character through an understandable guided process, and experienced players can freely edit every step.
- Point allocation accurately displays budgets, group-wide changes, final values and rule conflicts. Drafts can be saved even before the budget is balanced.
- Portraits, backgrounds and character data remain available across restarts and offline.
- The digital sheet supports checks by tapping skills or aptitudes, updates HP and IP and displays recent changes in a traceable manner.
- Free, initiative and weapon rolls work entirely offline and display all individual results and modifiers.
- Quick rules are searchable offline. Help in the editor, character sheet and dice dialog leads to the relevant rule section.
- The A4 PDF contains the full character, including portrait when provided, statistics and inventory, and is readable even for longer entries.
- An exported character package can be imported on another device, preserving identity, portrait, skills, inventory and game state.

Potential later features include AI-generated portraits, an avatar editor, cloud synchronization, setting packs and shared campaign play.

## Open planning decisions

- Campaigns: local grouping and session notes only, extended game master features, or defer the module?
- What setting templates should be offered? Options include universal, historical and modern adventures, fantasy and science fiction.
- Should the visual style favour a modern role-playing dossier, an illustrated book or a neutral digital character sheet?
- The initial app rounds the critical D100 intervals down to whole die faces and always treats 1 and 100 as critical. The contradictory 3% example in the PDF is documented accordingly.

## Sources

- How to be a Hero e. V. and wiki community, HTBAH rulebook, PDF edition dated 21 December 2026. In particular, the chapters on aptitudes, skills, hit points, inspiration points, advantages and disadvantages, calculated character creation, dice and checks, combat, and the standard sheet on p. 31. The PDF specifies [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/) for the wiki texts. Attribution and license terms apply to redistributed material adapted from the wiki.
- [D&D Beyond – public character builder](https://www.dndbeyond.com/play/characters/build), examined in the browser on 22 December 2026.
- [D&D Beyond – product overview](https://www.dndbeyond.com/en/players), examined in the browser on 22 December 2026.
