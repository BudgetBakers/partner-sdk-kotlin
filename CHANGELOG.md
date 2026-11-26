# Changelog

All notable changes to this SDK are documented in this file. The format
follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the
SDK adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- `Connection.refreshState`: the state of the newest data fetch (`running`,
  `succeeded` or `failed`), null when none has been recorded.

## [0.3.0] - 2026-11-13

### Added

- `Connection.lastRefreshedAt` and `nextRefreshPossibleAt`: the last
  successful data fetch (create, reconnect or refresh) and the earliest time a
  manual refresh is accepted.
- `RefreshAccepted.connectionId`: the connection being refreshed.
- `EnrichmentCategory.categoryKey` and `subcategoryKey`: the stable technical
  keys of the category and subcategory (e.g. `food_and_drinks`,
  `food_and_drinks__groceries`). The names are now filled, in English.

### Changed

- `connections.create`, `refresh` and `reconnect`, `connectSessions.create`
  and `get`, and `partner.getConfig` read the `{"data": ...}` envelope the
  partner API now answers on `/v2`, and still accept the bare body, so this
  version works before and after the API change. Return types are unchanged.
- `RefreshAccepted.nextRefreshPossibleAt` is `null` after a refresh is
  accepted: the cooldown is known only once the refresh finishes. Read the
  connection after `ConnectionRefreshSuccess`.
- A transaction that was not enriched when it was ingested (enrichment
  disabled for the partner at that time) now has a null enrichment instead of
  an UNKNOWN category.
- The connection lifecycle actions (`connections.create`, `delete`, `refresh`,
  `reconnect`, `revoke`) call their `/v2` paths. Request bodies are unchanged.

## [0.2.1] - 2026-10-08

### Added

- First release of the Kotlin/JVM server SDK, callable from Java: the whole
  Partner API v2 plus the five connection lifecycle actions, client-scoped
  calls, lazy cursor pagination, the hosted connect session helper with
  `waitForTerminal`, typed errors, retries with backoff on 429/5xx, automatic
  `Idempotency-Key` on creates, webhook verification and typed event parsing.
- Money as `BigDecimal` read from the exact wire token, with the `Money`
  helpers for exact cent arithmetic.
- Distributed as a source zip from the documentation site; Maven Central
  coordinates `com.budgetbakers:partner-sdk`.
