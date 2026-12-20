# REST API (`/api`, media-type versioned)

> All milestones. Conventions (nouns only, pagination, media type) and the error format are in `SPEC.md` §5. Access legend: **P** public, **U** authenticated (own data only; another user's or company's resource → 404), **A** ADMIN. Every list endpoint is paged (`Page` below = SPEC §5 paged shape).

## Auth and public

| Method | Path                           | Access | Notes                                                                             |
| ------ | ------------------------------ | ------ | --------------------------------------------------------------------------------- |
| POST   | /auth/registration             | P      | `{name,email,password,nif?,contact?,companyId,companyLocationId}` → 201 TokenPair |
| POST   | /auth/login                    | P      | `{email,password}` → 200 TokenPair                                                |
| POST   | /auth/refresh                  | P      | `{refreshToken}` → 200 TokenPair (rotates)                                        |
| POST   | /auth/logout                   | P      | `{refreshToken}` → 204 (the refresh token is the credential)                      |
| GET    | /auth/companies?q              | P      | Page `{id,name}` for the register form; `q` = case-insensitive contains on name   |
| GET    | /auth/companies/{id}/locations | P      | Page `{id,name}`                                                                  |

`TokenPair` = `{accessToken, accessTokenExpiresAt, refreshToken, refreshTokenExpiresAt, user:{id,name,email,role,companyId,companyLocationId}}`.

Pickers: `q` matches the company name only (a blank `q` lists all companies); locations are not searchable. Both sort by `name` only (default `name,asc`). An unknown company id on `/locations` → 404 `NOT_FOUND`.

Registration checks, in order: unknown `companyId` → 404 `NOT_FOUND`; location missing or in another company → 422 `LOCATION_COMPANY_MISMATCH` (BR-1); then `EMAIL_TAKEN`, `NIF_TAKEN` (BR-3).

## Me

| Method      | Path               | Access | Notes                                                                                                             |
| ----------- | ------------------ | ------ | ----------------------------------------------------------------------------------------------------------------- |
| GET / PATCH | /me                | U      | GET → `{id,name,email,nif,contact,role,company:{id,name},companyLocation:{id,name}}`; PATCH: `name, contact, nif` |
| PUT         | /me/password       | U      | `{currentPassword,newPassword}` → 204; revokes refresh tokens                                                     |
| GET         | /me/company        | U      | company, location + municipality, work schedule, current-year policy                                              |
| GET         | /me/holidays?year= | U      | Page of applicable holidays (BR-6)                                                                                |
| GET         | /me/entitlements   | U      | Page                                                                                                              |
| GET         | /me/balance?year=  | U      | `{year,annualDays,carriedOverDays,carriedOverExpiryDate,acceptedDays,pendingDays,availableDays}`                  |

## Administration

| Method    | Path                                                            | Access         | Notes                                                                     |
| --------- | --------------------------------------------------------------- | -------------- | ------------------------------------------------------------------------- |
| CRUD      | /companies[/{id}]?q                                             | A (GET: U own) | `{name}`; see below                                                       |
| CRUD      | /companies/{id}/locations, /locations/{id}                      | A              | `{name,address?,municipalityId}`; see below                               |
| CRUD      | /municipalities[/{id}]?q                                        | A (GET: U)     | `{name,district,country?}`, blank country → Portugal; see below           |
| GET / PUT | /companies/{id}/work-schedule                                   | A (GET: U own) | PUT `{name, days:[{dayOfWeek,isWorkingDay}]}`, exactly 7 entries (upsert) |
| CRUD      | /companies/{id}/vacation-policies?year, /vacation-policies/{id} | A (GET: U own) | `{year,annualDays,carryOverAllowed,carryOverExpiryDate?}`; see below      |
| CRUD      | /holidays[/{id}]?year&municipalityId&type                       | A              |                                                                           |
| POST      | /holidays/generation?year=                                      | A              | → 200 `{created}`                                                         |
| CRUD      | /users[/{id}]?companyId&role&active&q                           | A              | PUT may change role, company, location, isActive                          |
| PUT       | /users/{id}/password                                            | A              | reset → 204; revokes refresh tokens                                       |
| CRUD      | /users/{id}/entitlements, /entitlements/{id}                    | A              | unique (user, year)                                                       |

Companies: `q` = case-insensitive contains on name; sort `name` only. The list is ADMIN only; a USER may GET only their own company by id (another id → 404). Names are unique (`DUPLICATE`). Deleting a company with users → `RESOURCE_IN_USE` (BR-15); its locations, schedule and policies are deleted with it.

Locations: list (POST creates under the company; `Location` points to `/locations/{id}`) sorts by `name` only. Response `{id,companyId,name,address,municipality:{id,name,district,country}}`. The company can't be changed. Unknown company or municipality → 404 `NOT_FOUND`; name unique within the company (`DUPLICATE`); deleting a location with users → `RESOURCE_IN_USE` (BR-15).

Work schedule: one per company. Response `{id,companyId,name,days:[{dayOfWeek,isWorkingDay}]}` with `days` ordered 1 (Monday) … 7 (Sunday). GET: ADMIN any company, USER only their own (another company → 404); no schedule yet → 404 `NOT_FOUND` (callers fall back to Mon–Fri, BR-5). PUT creates or replaces it and returns 200 either way; `days` must hold exactly 7 entries, each `dayOfWeek` 1..7 once (`VALIDATION_ERROR` on `days`). Unknown company → 404. Deleted with its company.

Vacation policies: list (POST creates under the company; `Location` points to `/vacation-policies/{id}`) sorts by `year` only, newest first by default; `year` filters to that year (used to prefill entitlements, BR-8). Response `{id,companyId,year,annualDays,carryOverAllowed,carryOverExpiryDate}`. GET (list and item): ADMIN any, USER only their company's (another company → 404). `year` ≥ 2021, `annualDays` ≥ 1; `carryOverExpiryDate` is optional, allowed only when `carryOverAllowed` and must fall after the policy year (`VALIDATION_ERROR` on that field). One policy per company and year (`DUPLICATE`, BR-13). The company can't be changed; unknown company → 404. Deleted with its company.

Municipalities: `q` = case-insensitive contains on name; sort `name` (default), `district`, `country`. Name + district + country are unique ignoring case (`DUPLICATE`); deleting one still used by a location or holiday → `RESOURCE_IN_USE` (BR-15).

Users: ADMIN only (a USER gets 403, even for their own id; they use `/me`). List filters, all optional and combined: `q` = case-insensitive contains on name or email, `companyId`, `role` (`USER`/`ADMIN`), `active` (`true`/`false`); an unknown `role` → 400. Sort `name` (default), `email`, `createdAt`. Response `{id,name,email,nif,contact,role,isActive,company:{id,name},companyLocation:{id,name},createdAt}`; unknown id → 404. POST takes the registration fields plus `role` (the ADMIN sets the initial password; the user starts active) → 201 + `Location`; PUT takes `{name,email,nif?,contact?,role,companyId,companyLocationId,isActive}` (no password) → 200; DELETE → 204. Writes check, in order: company exists (404), location in that company (`LOCATION_COMPANY_MISMATCH`, BR-1), `EMAIL_TAKEN`, `NIF_TAKEN` (on PUT the user's own email and NIF don't count), then BR-14 (`SELF_LOCKOUT`, `LAST_ADMIN`). A PUT that changes role, company, location or `isActive` revokes the user's refresh tokens; other fields don't. Password reset takes `{newPassword}` (same policy as registration) → 204, unknown id → 404, and revokes the user's refresh tokens.

## Vacations

| Method | Path                                                  | Access | Notes                                                    |
| ------ | ----------------------------------------------------- | ------ | -------------------------------------------------------- |
| GET    | /vacations?year&status&userId                         | U / A  | Page; U sees own only; `userId` filter A only            |
| GET    | /vacations/{id}                                       | U / A  |                                                          |
| GET    | /vacations/preview?startDate&endDate&excludeId&userId | U / A  | `{days, availableDays, problems:[code]}`, no persistence |
| POST   | /vacations                                            | U / A  | `{startDate,endDate,userId?}`; `userId` A only → 201     |
| PUT    | /vacations/{id}                                       | U / A  | dates only; PENDING only                                 |
| DELETE | /vacations/{id}                                       | U / A  | PENDING only → 204                                       |
| POST   | /vacations/{id}/cancellation                          | U / A  | ACCEPTED → CANCELLED; → 200 VacationDto                  |
| POST   | /vacations/{id}/approval                              | A      | PENDING → ACCEPTED; → 200 VacationDto                    |
| POST   | /vacations/{id}/rejection                             | A      | PENDING → REJECTED; → 200 VacationDto                    |

## Suggestions

| Method | Path                          | Access | Notes                                                                       |
| ------ | ----------------------------- | ------ | --------------------------------------------------------------------------- |
| POST   | /suggestions/generation?year= | U      | → 200 `{created}` (replaces SUGGESTED rows for the year; then GET the list) |
| GET    | /suggestions?year&status      | U      | Page                                                                        |
| POST   | /suggestions/{id}/acceptance  | U      | → 201 VacationDto                                                           |
| POST   | /suggestions/{id}/dismissal   | U      | → 200 SuggestionDto                                                         |

## Imports

| Method | Path                 | Access | Notes                                       |
| ------ | -------------------- | ------ | ------------------------------------------- |
| POST   | /imports             | U / A  | multipart `file` → 202 ImportDto            |
| GET    | /imports             | U / A  | Page; U own, A all                          |
| GET    | /imports/{id}        | U / A  | ImportDto with `errorCount`                 |
| GET    | /imports/{id}/errors | U / A  | Page `{rowNumber, message}`, by `rowNumber` |
| GET    | /imports/{id}/events | U / A  | `text/event-stream` (default version)       |
| GET    | /imports/template    | U / A  | xlsx (default version)                      |
