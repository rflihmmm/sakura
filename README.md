# Sakura

Sakura is a mobile money management application for Android and iOS, built with Kotlin Multiplatform and Compose Multiplatform.

The name Sakura combines **Saku**, meaning wallet, and **Rancangan**, meaning plan. In English, it represents **Wallet + Plan**: one place to record money, understand spending, and plan finances.

## Standard money management features

Sakura is intended to support common features found in personal finance applications:

- Dashboard with current balance, income, expenses, and recent activity
- Income and expense tracking
- Custom transaction categories
- Monthly budgets and spending limits
- Budget progress and spending summaries
- Recurring income and expenses
- Savings goals with progress tracking
- Account management for cash, bank accounts, and other wallets
- Transaction search, filtering, and sorting
- Spending reports by category and time period
- Calendar view for financial activity
- Notes and attachments for transactions
- Data backup, restore, and export
- Notifications for budgets, recurring payments, and savings goals
- Secure access using device authentication where supported

These features describe the planned scope of the application. Availability may change as development continues.

## Project structure

- [/iosApp](./iosApp/iosApp) contains the iOS application. Even when sharing UI with Compose Multiplatform, the iOS app still needs this entry point. Add SwiftUI code for the iOS application here.

- [/shared](./shared/src) contains code shared across Compose Multiplatform applications. It includes several source sets:
  - [commonMain](./shared/src/commonMain/kotlin) contains code shared across all targets.
  - Other source sets contain Kotlin code compiled only for their named platform. For example, use [iosMain](./shared/src/iosMain/kotlin) for Apple platform-specific code and [jvmMain](./shared/src/jvmMain/kotlin) for Desktop JVM-specific code.

## Running the apps

Use the run configurations in your IDE toolbar. You can also use these commands:

- Android app: `./gradlew :androidApp:assembleDebug`
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it there.

## Running tests

Use the run button in your IDE's editor gutter, or run these Gradle tasks:

- Android tests: `./gradlew :shared:testAndroidHostTest`
- iOS tests: `./gradlew :shared:iosSimulatorArm64Test`

## Learn more

- [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)
