# test-core

Multi-module test automation core providing base utilities and specialized frameworks for Web (Playwright) and Mobile (Appium) automation.

> **New here? Read [GUIDE.md](GUIDE.md) first.** It shows the enum-driven pattern the framework is built around — one
> generic click/type/verify step for every element of every page or screen — with a step-by-step walkthrough for web
> and mobile, how to wire it with Spring, and what the base module offers.

## Project Structure

This repository is a Maven multi-module project:

- **`base`**: Shared core utilities including custom assertions (`Softly`, `Hardly`), a base API request spec (`BaseApiSpec`), scenario context, logging (`FailureCatcher`), common UI states (`FieldState`, `ButtonState`, `ToggleState`, `VisibleState`, `AssertionState`), and a BDD feature-file sync engine that syncs tagged Gherkin scenarios to TestRail and Azure DevOps.
- **`web`**: Web automation framework built on top of [Microsoft Playwright](https://playwright.dev/java/).
- **`mobile`**: Mobile automation framework built on top of [Appium](https://appium.io/) and Selenium, supporting both Android and iOS.

## Consuming this library

Published via [JitPack](https://jitpack.io/). Add the JitPack repository and the module(s) you need as a dependency, pinned to a released tag (e.g. `5.4.1`):

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>com.github.dnestr332.test-core</groupId>
        <artifactId>base</artifactId>
        <version>5.4.1</version>
    </dependency>
    <!-- and/or web / mobile -->
</dependencies>
```

## Requirements

- **Java**: JDK 21
- **Maven**: 3.8+
- **Lombok**: Required for compilation (plugin installed in IDE)
- **Playwright Dependencies**: For web automation (run `mvn exec:java -e -D exec.mainClass=com.microsoft.playwright.CLI -D exec.args="install"` if needed)
- **Appium Server**: Required for mobile automation

## Setup & Installation

Clone the repository and install the artifacts to your local Maven repository:

```bash
mvn clean install -DskipTests
```

## Scripts & Commands

- **Build all modules**: `mvn clean compile`
- **Run all tests**: `mvn test`
- **Install to local repository**: `mvn clean install`
- **Run tests for a specific module**:
  ```bash
  mvn test -pl base
  ```

# 5.4.1

## Base Core

### Changes
- `TestRailCaseSyncClient.createCase` logs the raw `add_case` response at DEBUG instead of INFO, so a sync prints
  one `Created TestRail case C<id> - '<title>'` line per case

# 5.4.0

## Base Core

### Additions
- `BannerPrinter.print(from, to, values)`: the classpath banner in your own gradient

### Changes
- `BannerPrinter.print(values)` draws a `banner.txt` at the root of the classpath (`src/main/resources/banner.txt`)
  above the values, so a suite keeps its logo as a plain file instead of a Java string. With no `banner.txt` it prints
  the values alone, as before; one that isn't UTF-8 text or can't be read is left out with a warning, never failing
  the run. `print(logo, ...)` still draws exactly the text it is given

# 5.3.0

## Base Core

### Additions
- `BannerPrinter`, the run's start-up banner: the run's settings as aligned `key › value` lines under an optional
  ASCII-art logo drawn in a colour gradient (`print(values)`, `print(logo, values)`, `print(logo, from, to, values)`).
  The logo is the caller's; a one-character logo takes the first colour

# 5.2.0

## Base Core

### Additions
- `BaseApiSpec.blacklistedHeaders()`, the request headers a failed call's log hides (`Api-Key`, `X-Api-Key`); override
  to add a service's own credential header, keeping these with `super`

### Changes
- A failed call's log hides credential request headers, whatever their case: REST-assured's default sensitive ones
  (`Authorization`, `Proxy-Authorization`, `Cookie`) and `blacklistedHeaders()`. Bearer tokens and API keys used to
  print in full. Response headers still print as received: REST-assured builds that log without the blacklist

# 5.1.0

## Breaking changes

### Base Core
- `TextUtils.getStringAsDoubleReplaceCommas` is gone: `getStringAsDouble` reads thousands separators

### Base Core / Web Core / Mobile Core
- `PrettyPrinter`, `WebPrettyPrinter` and `MobilePrettyPrinter` are gone: `FailureCatcher` writes the action line
  itself and a subclass implements `describe(locator)`. `WebFailureCatcher` and `MobileFailureCatcher` take no
  constructor argument (`new MobileFailureCatcher()`), so a Spring config drops its printer bean

## Base Core

### Additions
- `BaseScenarioContext.putToMap` / `putToMapIfAbsent` / `getMap`, the map counterpart of `addToList` / `getList`, for typed and dynamic keys; `putToMapIfAbsent` keeps the first value, for remembering a record's original state

### Changes
- `TextUtils.getStringAsDouble` reads thousands separators (`"-1,234.56"` → `-1234.56`); a comma counts only before
  a group of three digits
- A `WaitUtils` timeout names what was awaited: `waitUntil`, `waitUntilIgnoringExceptions` and `waitForValue` pass the
  message to Awaitility, as `waitUntilOnCallerThread` already did
- Action log lines print the action name as declared (`CLICK`, not `click`)

## Mobile Core

### Changes
- `GestureUtils.dragAndDrop` with a zero hold sends no pause before the move; the gestures and
  `DeviceUtils.openIosNotificationCenter` share one pointer builder
- A fallback warning names the action with spaces (`LONG PRESS`, not `long_press`)

### Fixes
- `XcrunUtils.getIosSimulatorAppVersion` reads the app bundle's Info.plist when `simctl appinfo` gives no version: Xcode 26's `simctl` leaves `CFBundleShortVersionString` out, so an installed app read as not installed

# 5.0.1

5.0.0 was tagged but never built on JitPack (its image had a Maven too old for the compiler plugin); 5.0.1 is that
release, built with Maven 3.9.9.

## Breaking changes

### Mobile Core
- A screen nests its element enum, and each constant carries its locator. `ScreenElement` (`getLocator()`) replaces
  `Clickable`, without its clickable flag: one locator, built however the suite likes (`TestIdLocators.byTestId`, an
  id, an XPath). `DualLocatorElement` extends it for an app whose Android and iOS builds need different locators.
  A constant whose locator needs logic overrides `getLocator()` itself
- `BaseScreen`, `Screen`, `Closable`, `AppScreen` and `BaseScreenResolver` are gone: nothing resolves a screen
  object before acting on one of its elements
- `BaseActionFlow` and `BaseAssertionFlow` take only `ElementActions`. `tap`, `type`, `text`, `setChecked` and the
  `verify*` checks take the element alone (`tap(element)`), and a failure names it as `EditProfileElement.PROFILE_SAVE_BUTTON`.
  `verifyItemState` is `verifyButtonState`, as on the web module
- `MobileElementUtils` -> `ElementUtils`, `MobileValidationUtils` -> `ValidationUtils`: the package already says mobile
- `SimctlUtils` -> `XcrunUtils`: it runs `xcrun simctl` for a simulator and `xcrun devicectl` for a real iPhone
- `AppInteractionUtils` is split by what its methods do: the gestures are `GestureUtils`; `hideKeyboard`,
  `tapIosKeyboardDoneButton` and `typeIntoFocusedElement` move to `DeviceUtils`; `getPageSourceTexts` moves to
  `ElementUtils`
- `DeviceControlUtils` -> `DeviceUtils`, named like the other utils after what it works on

### Base Core
- Element actions log one line each once they end instead of a start line and an `OK` line:
  `👉 click        0.10s  role=button[name="LOGIN"i]`. The locator prints once, without Playwright's `Locator@` and
  `internal:` prefixes, and a mobile `By.id: x` reads `id=x`. A typed value is quoted, and masked when the locator
  mentions a password. An action slower than 3 s logs at WARN, a failure at ERROR with the error's first line. The
  logger is `ElementActions`
- `PrettyPrinter`'s `start` / `ok` / `fail` are `done` / `failed`; a subclass implements `describe(locator)` instead of
  `getLocatorType` / `getLocatorValue` / `extractLocatorFromMessage`
- `BaseFailureCatcher` -> `FailureCatcher`, and the web and mobile ones (`FailureCatcher` in each module) ->
  `WebFailureCatcher` / `MobileFailureCatcher`, named like `WebPrettyPrinter` / `MobilePrettyPrinter`
- `TestFailureContext` is removed: nothing read the error it kept
- `LogStyles` keeps the ANSI colours and the `ACTION` marker; the emoji, meme and `[OK]`-style constants are removed.
  Log messages carry no emoji or colour codes, so the log level and the logback pattern do that job

## Changes

### Mobile Core
- `BaseActionFlow.setChecked` ticks or unticks a box, tapping until it reads as wanted (a box can open ticked, and on
  iOS a tap right after the screen opens can be dropped)
- `TestContext.requireAndroid` / `requireIos` refuse a platform-only call on the other platform, naming it (were
  `PlatformGuards`), for a consumer's own Android-only or iOS-only method
- `AdbUtils.isAndroidAppInstalled` / `clearAndroidAppData`
- `XcrunUtils.rebootIosSimulator` / `setIosSimulatorLocation` / `grantIosSimulatorPrivacy` / `revokeIosSimulatorPrivacy` /
  `clearIosSimulatorAppData` (empties the data container and resets the keychain, so the app starts signed out)
- `XcrunUtils.isIosDeviceAppInstalled`, for a real iPhone, through `xcrun devicectl` (simctl does not reach one)
- `DeviceUtils.getForegroundAppId`, the package or bundle id of the app in front, on both platforms

# 4.0.5

## Changes

### Base Core / Mobile Core
- Static-only helper classes use Lombok's `@UtilityClass` instead of a hand-written private constructor, `final` and `static`. The compiled API is unchanged: the classes are still final, with static members, and cannot be instantiated

# 4.0.4

## Changes

### Base Core
- `BaseApiClient` -> `BaseApiSpec`: same methods, plus a `filters()` hook for REST-assured filters applied to every spec (e.g. a report attachment), and every spec logs the full request and response when a `then()` check fails
- `Hardly` lives in `com.dnestr.base.assertions` only; the web and mobile copies are removed. For a web assertion that retries on a `Locator`, use Playwright's `PlaywrightAssertions.assertThat(locator)`

### Web Core
- `TestBrowser` moved from `com.dnestr.web.enums` to `com.dnestr.web.config`
- `ElementActions.text` falls back to `inputValue` only on form controls (`<input>`, `<textarea>`, `<select>`), since Playwright throws for any other element

### Mobile Core
- On iOS `ElementActions.click` taps once two reads of the element's position agree: UIKit drops a tap on a view still sliding in, such as a sheet being presented
- `ElementActions.clickNative` (the fallback after a failed click) refuses on iOS an element that is not on screen — scrolled away or under the keyboard — with an `ElementNotInteractableException` saying so; both iOS fallbacks are coordinate taps, which used to press whatever was drawn there instead (a key of the keyboard, the tab bar). On both platforms it also refuses a disabled element, where the tap did nothing yet the step logged OK
- `BaseAssertionFlow.verifyVisible(..., HIDDEN)` waits up to the short timeout for the element to go, instead of failing while it is still animating away
- `AppInteractionUtils.scrollIntoView` on iOS returns an element already on screen without scrolling, then drags up until it shows, and only then scrolls by predicate (`mobile: scroll`, for an element above the current position). On a React Native `ScrollView` that scroll goes back and forth for about a minute before failing; it still throws when neither reaches the element
- `AppInteractionUtils.dragUpUntil` drags from 45% to 15% of the screen height, above a bottom footer or keyboard where a drag scrolls nothing

## Fixes

### Mobile Core
- `FallbackActions.clickNativeByPlatform` on Android no longer throws `ClassCastException`: java-client 11 returns an `AppiumWebElement`, which is not a `RemoteWebElement`
- `MobileValidationUtils.isChecked` reads React Native's iOS value for a checkbox, `checkbox, checked` / `checkbox, not checked`, which it used to read as unchecked either way

## Base Core

### Additions
- `RateLimitRetry.onRateLimit` - re-sends a call answered with `429 Too Many Requests`, waiting the server's `Retry-After` or a linear back-off, and returns the last 429 once the retries are used up

## Mobile Core

### Additions
- `MobileElementUtils.referenceId` - the element's WebDriver reference for `mobile:` commands, for `AppiumWebElement` and `RemoteWebElement` alike
- `AppInteractionUtils.dragUpUntil` - finger drags up until a condition holds; a React Native scroll view can ignore WebDriverAgent's swipe, but not a drag
- `ElementActions.isHidden` and `DriverWait.invisibleShort` - whether / wait until an element is gone or no longer displayed, within the short timeout
- `SystemLocators.iosAlert`, `iosAlertTitle` and `iosAlertMessage`
- `FallbackActions.requireTappable`

# 4.0.3

## Breaking Changes

### Mobile Core
- `DeviceControlUtils.setAndroidHeadsUpNotifications(udid, SwitchState)` takes a `SwitchState` instead of a `boolean`
- `MobileElementUtils` and `MobileValidationUtils` are `final`

## Behaviour changes

### Mobile Core
- `AppInteractionUtils.hideKeyboard` on iOS presses the keyboard's own Return or Done key when WebDriverAgent cannot dismiss it (React Native's default keyboard has no other way out), and taps near the top only if the keyboard is still up. Next, Go and Search are never pressed, since they move focus or submit
- `AppInteractionUtils` builds no locators of its own: system UI comes from `SystemLocators`, test ids from `TestIdLocators`

## Base Core

### Additions
- `states.ValidState` - `VALID` / `INVALID`, for a field's validity

## Mobile Core

### Additions
- `SystemLocators.iosKeyboardDismissKey` (the keyboard's Return or Done key) and `iosKeyboardDoneButton` (Done on the keyboard's toolbar)
- `TestIdLocators.iosTestIdPredicate`, `iosByTestIdPredicate` and `androidScrollIntoViewByTestId`, used by `AppInteractionUtils.scrollIntoView`

## Other
- Javadoc on every public type and method
- README's dependency snippet uses JitPack's multi-module group id, `com.github.dnestr332.test-core`
- Dependencies: Appium java-client 11.0.0, Selenium 4.52.0, Playwright 1.64.0, REST Assured 6.3.0, commons-codec 1.23.0, SLF4J 2.0.20, Lombok 1.18.48; tests on JUnit 6.1.3 and Mockito 5.24.0; maven-compiler-plugin 3.16.0. None of the resolved dependencies has a known vulnerability in OSV

# 4.0.2

## Breaking Changes

### Base Core
- `ElementUtils` -> `TextUtils`

### Mobile Core
- `MobileDeviceUtils` is split by where the action happens: `DeviceControlUtils` controls the device and the app from outside it (lifecycle, background, deep links, orientation, keys, lock, network, location, clipboard, notifications, camera, recording); `AppInteractionUtils` acts inside the app (taps and gestures, swipe and scroll, keyboard, screen texts)
- `MobileDeviceUtils.disableAndroidPushNotifications` is removed: without a udid adb refuses to pick a device when several are attached. Use `DeviceControlUtils.setAndroidHeadsUpNotifications(udid, enabled)`
- `BaseActionFlow` takes `(ElementActions, BaseScreenResolver)`, as the web module's takes its page resolver
- `BaseAssertionFlow` takes `(ElementActions, BaseScreenResolver)`, holds the element checks and takes the screen as an `AppScreen` constant, as the web module's takes a page constant

## Behaviour changes

### Mobile Core
- `AppInteractionUtils.hideKeyboard` (was `MobileDeviceUtils.hideKeyboard`) does nothing when no keyboard is shown, and on Android no longer presses Back when the hide fails: Back left the screen whenever the keyboard was not really up (an emulator with a hardware keyboard reports one shown while drawing none). iOS still falls back to a tap near the top

## Base Core

### Additions
- `WaitUtils.waitUntilOnCallerThread` - polls on the calling thread, for conditions that read thread-bound state (scenario-scoped beans, `ThreadLocal`s)
- `WaitUtils.sleepSeconds(seconds, reason)` - a fixed sleep that logs why
- `EnumUtils.parseSealed` - resolves a constant across the enums a sealed interface permits
- `TextUtils` - reads values out of UI text: `getStringAsDouble` and `getStringAsDoubleReplaceCommas` (moved from `ElementUtils`), `getAmountAfterLast` (the amount after the last currency marker), `lastDigits` (last N digits of a phone or card number), `parseDateTime` (UI dates against several patterns, with a default year)
- `CommonUtils` - `prettyClassName` (simple class name without a runtime proxy suffix) and `isSorted`
- `ProcessUtils.run` - runs a command-line tool with a timeout and returns its output lines
- `AllureReportUtils` - writes Allure's `environment.properties` and `executor.json`
- `tools.faultproxy` (`FaultProxy`, `FaultRule`, `Fault`, `ProxiedRequest`) - an HTTP/1.1 keep-alive proxy that answers, delays, refuses or drops matched requests, for testing an app against a flaky backend
- `ElementAction.LONG_PRESS` and `DOUBLE_TAP` log labels

## Mobile Core

### Additions
- `GUIDE.md` - how the framework is meant to be used: the enum-driven pages and screens, generic steps, Spring wiring, the base module, and where each helper lives
- `AppInteractionUtils` (inside the app):
  - gestures: `doubleTap`, `dragAndDrop`
  - scrolling: `scrollIntoView(id)` and `scrollIntoView(id, timeout)` (Android `UiScrollable`, iOS `mobile: scroll` by name predicate), `swipeUpUntil`, `isScrollableBySwipeUp`
  - keyboard: `typeIntoFocusedElement`, `tapIosKeyboardDoneButton`
  - screen content: `getPageSourceTexts`
- `DeviceControlUtils` (outside the app):
  - apps: `runAppInBackground`, `openDeepLink`
  - keys and device state: `pressHome`, `pressAndroidKey`, `pressAndroidBack`, `lockDevice`, `unlockDevice`, `setAndroidConnectivity`, `setDeviceLocation`, `getClipboardText`, `getUdid`
  - notifications: `getAndroidNotifications`, `openAndroidNotifications`, `openIosNotificationCenter`, `setAndroidHeadsUpNotifications`
  - media: `injectAndroidEmulatorCameraImage`, `startScreenRecording`, `stopScreenRecording`
- `AdbUtils` - Android device control through adb by udid: devices and emulators, shell and emulator console, permissions and their flags, foreground package, app version, force-stop, UiAutomator2 server reset, location services, time zone, emulator GPS fix, reboot-and-wait
- `SimctlUtils` - booted iOS simulators, an installed app's version and push delivery (`sendIosSimulatorPush`), through `xcrun simctl`
- `ElementActions`: `clickIfVisible`, `clickIfAppears`, `clickUntilVisible`, `clickWhileVisible`, `isVisible(locator, timeout)`, `longPress`, `doubleTap`, `append`
- `DriverWait`: `visible(locator, timeout)`, `absent`, `untilStable`
- `MobileElementUtils`: `centerOf`, `getId`, `closestToCenterY`, `childText`, `replaceValueByBackspace`
- `MobileValidationUtils.isChecked`
- `SystemActions` - taps the OS's own UI on both platforms: `tapAlertButton`, `answerPermissionPrompt`, `tapNotification` (Android's shade, iOS's Notification Center), `takeAndroidEmulatorCameraPhoto`
- `locators.TestIdLocators` (`byTestId`, `byAnyTestId`, `firstByTestIdPrefix`, `allByTestIdPrefix` - a React Native testID on both platforms), `locators.SystemLocators` (permission, alert, notification and camera controls, including `iosNotification`), `locators.XPathUtils.literal` (quotes any text, both quote kinds included)
- `screens.AppScreen` and `screens.BaseScreenResolver` - a screen enum and the lookup from it to its `BaseScreen`, mobile's counterpart to the web module's `AppPage` and `BasePageResolver`
- `BaseAssertionFlow` element checks: `verifyVisible`, `verifyTextEquals`, `verifyTextContains` (re-read for up to 10 s; `textMatches` is the hook for keywords), `verifyItemState`, `verifyFieldState`
- `BaseActionFlow`: `tap`, `type` and `text` by screen enum

### Other
- A method that works on one platform only names it (`pressAndroidBack`, `tapIosKeyboardDoneButton`) and throws `UnsupportedOperationException` on the other
- Element-center maths in `longPress`, `doubleTap` and `FallbackActions` now goes through `MobileElementUtils.centerOf`
- Unit test coverage added for every addition

# 4.0.1

## Mobile Core

### Additions
- `MobileDeviceUtils.longPress` - presses and holds the center of an element for a given duration
- `MobileDeviceUtils.drawWithFinger` - draws a continuous zigzag inside a box (e.g. to fill a signature pad); throws `IllegalArgumentException` if `strokes < 1`
- `DriverWait.waitForAlert` - waits for a native alert (e.g. an OS permission dialog) and returns it

### Other
- `MobileDeviceUtils.tapByCoordinates` no longer pads its gesture with a leading empty pause
- Unit test coverage added for `MobileDeviceUtils` and `DriverWait`
- Appium bumped to 10.1.1, Jackson to 2.22.4

# 4.0.0

## Breaking Changes

### Base Core
- `BasePrettyPrinter` -> `PrettyPrinter`

### Web Core
- `com.dnestr.web.logs.PrettyPrinter` -> `WebPrettyPrinter`

### Mobile Core
- `com.dnestr.mobile.logs.PrettyPrinter` -> `MobilePrettyPrinter`
- `com.dnestr.mobile.pages` -> `com.dnestr.mobile.screens` (`BaseScreen`, `Screen`, `Clickable`, `Closable`)
- `com.dnestr.mobile.enums.MobilePlatform` -> `com.dnestr.mobile.context.MobilePlatform`

## Base Core

### Additions
- `CsvReaderUtils` - reads small CSV test-data files (`readRows`) and looks up a cell by key column (`cell`); supports quoted cells and a leading UTF-8 BOM
- `BaseScenarioContext.addToList` / `getList` for accumulating values under one key, for both typed and dynamic keys

### Other
- Unit test coverage added for `CsvReaderUtils`, `WaitUtils`, the new `BaseScenarioContext` list helpers, and mobile's `MobilePrettyPrinter`

# 3.0.2

## Web Core

### Other
- `BasePage.onlyMatch` now delegates to `ElementActions.waitForCondition` instead of calling `Page.waitForCondition` directly
- Javadoc added for `BasePage`'s scoped `byRole` overloads, `onlyMatch`, and `isTextVisible`
- Unit test coverage added for `BasePage`

# 3.0.1

## Breaking Changes

### Base Core
- Renamed `VisibleState.NOT_VISIBLE` to `VisibleState.HIDDEN`

## Base Core

### Fixes
- `mockito-core`'s inline mock maker now loads as a build-time `-javaagent` via Surefire instead of self-attaching dynamically, removing the JDK "dynamic agent loading" warning

### Other
- Javadoc added across `base`

## Web Core

### Additions
- `ElementActions.waitForCondition`, `isVisibleWithinTimeout`, `isHiddenWithinTimeout`, `clickIfVisible` - generic, non-throwing bounded waits
- `ElementActions.waitForStability` reworked: added an absolute max-wait cap so it can no longer hang indefinitely under continuous DOM mutation, added `characterData` observation, and made the debounce/max-wait configurable

### Other
- Javadoc added across `web`

## Mobile Core

### Fixes
- `MobileDeviceUtils.swipe` now respects the requested `direction` on Android (previously always swiped up, regardless of the argument)

### Other
- Javadoc added across `mobile`

# 3.0.0

## Breaking Changes

- Renamed the repository from `dnestr-test-core` to `test-core` (update the JitPack multi-module groupId accordingly)
- Renamed modules and artifacts for brevity, since the `dnestr` prefix was redundant with the `com.github.dnestr332` groupId:
  - `dnestr-base-core` -> `base`
  - `dnestr-web-core` -> `web`
  - `dnestr-mobile-core` -> `mobile`
- No package or code changes - only module/artifact names and directory layout

# 2.0.8

## Base Core

### Additions
- Added a generic BDD feature-file sync engine (`com.dnestr.core.tools.bddsync`) that scans `.feature` files for tagged scenarios and rewrites their tags after syncing to an external test management tool
- Added TestRail integration (`com.dnestr.core.tools.testrail`) - creates TestRail cases from scenarios tagged `@sync` and tags them back with the created case ID
- Added Azure DevOps integration (`com.dnestr.core.tools.ado`) - creates or updates ADO test cases from scenarios tagged `@S:` (sprint) and `@us:` (PBI IDs), resolving/creating the sprint's test suite and linking PBIs; scenarios already tagged `@tc:` are updated in place instead of re-created
- Added `jackson-databind` dependency, required by RestAssured to serialize the request bodies used by the new TestRail/ADO clients

# 2.0.0

## Breaking Changes

### Base Core
- Reorganized package structure
- Added FieldState
- Improved state handling

### Web Core
- BaseElement -> PageElement
- BaseTableCell -> TableColumn
- AppTable -> PageTable
- Refactored assertion flows

### Mobile Core
- Reorganized package structure
- Added AppAction
- Moved MobilePlatform to enums
- Improved flow architecture
