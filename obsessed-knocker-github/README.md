# The Obsessed Knocker (Fabric 1.20.1)

Needs Fabric API and GeckoLib 4.8.6 (Fabric, 1.20.1) in the mods folder.

Build: push to GitHub and download the artifact from the Actions tab, or run `gradle build` (Java 17, Gradle 8.12).

## Gear

Right-click him with a pickaxe, shovel, hoe, axe or sword and he takes it. Swords and spare axes go to his weapon slot, other tools to his tool slot. He mines with whichever of the two is fastest for the block and fights with whichever hits harder. Right-click with armor to dress him; he wears it visibly. Crouch and right-click with an empty hand to take everything back.

## Scene extras

In `knocker.json`, `scenes.honey` and `scenes.zoom` list which scenes play the honey bottle drinking sound and the slow camera zoom (default `[1]`, meaning scene 1 only; use `[1,2,3]` for all). Scene 2 ends with a slime jump and landing sound. When scenes are on cooldown, crouching next to him plays a fish flop, shows hearts and gives +20 bond. If you stay still for about 10 seconds he walks to a nearby wall and leans on it. Mobs treat him like a player target, and at Familiar bond or higher he counts toward the night-skip sleep requirement.

## Love effect

Playing any of the three sneak scenes gives you the Love effect for 3 minutes: your hunger does not go down and each hunger icon gets a pink outline. You can also give it with `/effect give @s knocker:love`.

## Settings screen

Open it with Mod Menu (Mods, Obsessed Knocker, the settings button), with `/knocker config`, or with the Mod settings button in his menu. It edits `config/knocker.json`: night behaviours, scene placement (forward, sideways, height, turn, pose), the held item position and tilt, your custom phrases and edits to his built-in replies. Save and close writes the file and applies it immediately. Escape discards.

## Custom phrases

Edit `config/knocker.json` (created on first launch). It reloads by itself within 5 seconds, or run `/knocker reload`. `/knocker config` prints the file path.

`phrases` adds your own chat phrases. Each one can have `say`, `match`, `replies`, `tierReplies`, `actions`, `bond`, `minBond`, `maxBond`, `cooldown`, `anywhere`, `menu`, `label`, `enabled`. See `_examples` inside the file.

Actions: sit, stand, follow, stopfollow, come, guard, hug, pet, hand, dance, wait, scene (or scene:1, scene:2, scene:3), lie, blackbed, jump, swing, stalk, rush, steal, burn, sneak, crawl, standup, calm, category:NAME, say:TEXT, bond:+N, command:SERVER_COMMAND.

`scene` plays the sneak scene without needing to crouch in front of him. The knocker must be within 16 blocks.

## Night behaviours

At night he can start stalking (walks to doors and windows near you and knocks), burning (ignites logs, leaves, grass and chests nearby, only if mob griefing is on), stealing (takes up to 16 items from a few slots of a nearby chest; he gives them back when your bond is Familiar or higher, or they drop if he dies) and rushing (charges and hits you, only at bond Stranger or Watched). Rush is off if you turn Combat off in the View bond menu. Tune or disable this with `"haunting": {"auto": true, "gap": 1800}` in the config (`gap` is the minimum ticks between behaviours). The sneak state copies your crouching when you crouch and stand four times quickly at bond 100 or more, and crawl is used when he approaches windows.

`overrides` edits his built-in replies for a category: `{"whoAreYou": {"mode": "add", "replies": ["..."]}}`. Use `"mode": "replace"` to drop the built-in lines. Use `tiers` for per-bond-tier lines (0 to 3).

To make a phrase trigger a built-in reply, use `"actions": ["category:NAME"]`.

Category names: afraidOf, ambient, areYouFollowing, areYouReal, areYouWatching, beFriends, beenThinking, builtHouse, caughtYou, comeCloser, compliment, customOpt1, customOpt2, customOpt3, doYouLoveMe, doYouRemember, doYouSleep, doneBefore, dontGo, findCave, findMe, findVillage, followOff, followOn, goAway, goingMining, goodMorning, goodNight, goodbye, hello, help, howLong, howMuch, hug, hugKnocker, iCanHearYou, iKnow, iLoveYou, iMissYou, iSeeYou, imSad, kiss, lieOnBed, missedYou, needFood, no, notScared, notYours, pathetic, petKnocker, pleaseLeave, poem, proveIt, q_bye, q_come, q_hello, q_no, q_ok, q_shutup, q_sorry, q_thanks, q_want, q_watching, q_who, q_yes, rememberGoAway, rememberILoveYou, rememberLooks, rememberName, romantic, secret, silence, sitObey, sitRefuse, sorry, standUp, stayWithMe, stopWatching, tellTrue, thankYou, thinkOfMe, waitKnocker, wereYouHuman, whatAreYou, whatDidTheyDo, whatDoYouLike, whatDoYouWant, whatHappenedAfter, whenNotHere, whereDay, whoAreYou, whyChooseYou, whyMe, yes, youScareMe, youreNotReal

Credits: mod by sooy. Bedrock addon by Poosh, original concept by m_productions15.
