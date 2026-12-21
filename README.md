# QueueProService

Queue management system running inside a Telegram bot, built with Kotlin and SQLite.

Physical waiting lines at university offices, clinics, and small service counters waste a lot of time, while dedicated kiosk hardware or standalone mobile apps are usually too expensive or create too much friction for everyday use. QueueProService moves the whole flow into Telegram - clients book a time slot in a few taps without registering a new account, and anyone running a desk can manage their queue straight from their phone.

## How it works

|                     Clients                     |                    Operators                    |
| :---------------------------------------------: | :---------------------------------------------: |
| <img src="./screenshots/1.webp" height="350" /> | <img src="./screenshots/3.webp" height="350" /> |
| <img src="./screenshots/2.webp" height="350" /> |                                                 |

Both roles work inside the same bot.

### Clients
- `/book` — browse available service desks (paginated), pick a date (quick buttons or manual input like `11.06` / `2026-11-06`), and choose a free time slot.
- `/my` — view active tickets with estimated arrival times and cancel a booking if plans change.
- Push notifications are sent automatically when a ticket is called or cancelled due to a no-show.

### Operators
- `/create_desk <name> [open-close] [slotMin] [maxWaitMin]` — register a new service desk (for example: `/create_desk Academic Advising 09:00-18:00 15 20`). Defaults are `09:00-18:00`, 15-minute slots, and 15-minute wait timeout.
- `/desk` — open the operator panel with inline controls to call the next client, start or finish serving, add a 10-minute delay, view the live queue board, or delete the desk.

## Architecture

The project is split into `domain`, `repository`, `service`, `telegram`, and `cli` packages, so the queue logic doesn't depend on Telegram or the database.

- Time slots are generated inside a desk's working hours and skip already booked times.
- If the current client runs late, adding a delay shifts the estimated time for everyone waiting behind them.
- A background worker checks called tickets every 10 seconds. If a client doesn't show up within the desk's wait limit, the ticket is cancelled, the client gets a message, and the desk is free again.
- One Telegram account can run one active desk at a time, and a desk can't be deleted while people are still in its queue.
- Data is saved in a local SQLite file (`queue.db`) with only basic info (chat ID, name, and username). On the first run, a few sample desks are added automatically so you can try the bot right away.

## Running locally

Requires JDK 21 (Gradle wrapper is included).

**Telegram bot mode:**
```bash
BOT_TOKEN=your_token_here ./gradlew run
```
You can also pass the token as an argument (`./gradlew run --args="your_token_here"`) or put `BOT_TOKEN=...` into a `.env` file when using the included IntelliJ `Main API` run configuration.

**Interactive CLI mode:**
```bash
./gradlew run --args="CLI"
```
Running without `BOT_TOKEN` also falls back to CLI mode. It uses a `VirtualClock`, which lets you manually advance time and test slot scheduling, delays, and no-show timeouts locally without a Telegram token.

## Tests

Tests cover time slots, delays, no-show timeouts, SQLite storage, and the main Telegram bot flows.

```bash
./gradlew test
```
