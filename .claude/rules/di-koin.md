# DI（Koin）登録ルール

エントリーポイント: `sharedUI` の `di/KoinHelper.kt` の `initKoin()`

| モジュール | ファイル | 登録方法 |
|---|---|---|
| `viewModelModule` | `sharedUI` `ui/di/ViewModelModule.kt` | `viewModel { XxxxViewModel(get(), ...) }` |
| `useCaseModule` | `sharedLogic` `domain/di/DomainModule.kt` | `single<Contract> { Impl(get(), ...) }` |
| `repositoryModule` | `sharedLogic` `data/di/DataModule.common.kt` | `single<Contract> { Impl(get(), ...) }` |
| `databaseModule` | `sharedLogic` `data/di/DataModule.common.kt` | `single<RamenNoteDatabase> { ... }` |
| `dataSourceModule` | `sharedLogic` `data/di/DataModule.common.kt` | expect/actual で定義 |
| `factoryModule` | `sharedLogic` `data/di/DataModule.common.kt` | expect/actual で定義 |
| `uiModule` | `sharedUI` `ui/di/UiModule.common.kt` | expect/actual で定義 |

---

## 判定基準（check-project-rule-compliance）

**チェック対象ファイル**: `ViewModelModule.kt` / `DomainModule.kt` / `DataModule.common.kt` / `UiModule.common.kt`、
および新規追加された ViewModel・UseCase・Repository・DataSource ファイル

| ID | 区分 | チェック項目 |
|---|---|---|
| DI-1 | 必須 | 新規追加された ViewModel・UseCase・Repository・DataSource が、上表の対応モジュールに登録されている |
| DI-2 | 必須 | 登録方法が規約どおり（ViewModel は `viewModel { }`、UseCase・Repository は `single<Contract> { Impl(...) }`） |
