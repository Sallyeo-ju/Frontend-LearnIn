# LearnIn (unified Student + Teacher app)

One Android app (Kotlin, Jetpack Compose, Material 3) with two roles.

## User flow
```
Login ── Forgot password ── (email sent)
  └─ Get started ─> Register ─> Role select ─> Student onboarding | Teacher onboarding ─> Home
```
Login role is decided by the account (mock: email starting with `guru` or `teacher` = Teacher, anything else = Student).

### Booking lifecycle (shared by both roles)
```
Student requests ─> Requested ─ teacher accepts ─> AwaitingPayment ─ student pays (QRIS) ─> Upcoming ─ teacher marks done ─> Completed ─ student reviews
                       │                                │
                       └ teacher declines > Declined    └ student cancels > Cancelled   (student can also cancel a Requested booking)
```
- Cancelling or refunding after payment is handled by the app admins (the Upcoming screen points to "Bantuan").
- Both roles see bookings that need attention under "Booking Aktif" on Beranda, as cards in the chat, and in their history screen. Tap one for its detail and actions.
- Payment is QRIS only. `QrisPlaceholder` reserves the space for the code; the backend supplies the real QR.

### Try the whole loop on one device (mock data)
1. Log in as a student (any email). Beranda > "Booking Aktif" shows a booking waiting for payment and one upcoming.
2. Open Andi Saputra > Hubungi Guru > fill the sheet > send. It appears as "Menunggu konfirmasi".
3. Log out, log in as `guru@x.com`. Beranda > "Booking Aktif" > open the request > Terima Booking.
4. Log back in as the student > pay with QRIS. The booking becomes "Terjadwal".
5. As the teacher, open it > Tandai Sesi Selesai. As the student, open it > Beri Ulasan.

## Structure (`app/src/main/java/com/learnin`)
- `MainActivity.kt` - single activity, hosts `AppNavHost`
- `navigation/AppNavHost.kt` - one NavHost; student routes plain, teacher routes prefixed `t_`
- `core/` - shared by both roles
  - `theme`, `ui` (components, `BookingUi.kt`, booking sheet, account UI, chat UI)
  - `auth` (login, register, forgot password, role select), `model` (incl. `BookingModels.kt`)
  - `data/BookingStore.kt` - mock shared booking list (see below)
- `student/` - student `data` (models, repository) and `ui/screens` (home, teacher profile, chat, checkout, orders, review, account)
- `teacher/` - teacher `data` (models, repository) and `ui` (home, student profile, chat, history/booking detail, account)

## Backend notes (everything marked `TODO(backend)` in code)
- `BookingStore` is MOCK ONLY: both fake repositories read and write it so the two roles can interact on one device.
  Replace it with real API calls; the status transitions in `BookingStore` are the contract the endpoints should enforce.
- Each role keeps its own repository interface (`LearnInRepository`, `TeacherRepository`).
- Chat messages are still separate per side (student and teacher chats do not share messages yet).
- Payment confirmation should come from the QRIS provider callback; the "Saya Sudah Bayar" button is a stand-in.
- Register and forgot-password call `AuthRepository` stubs; sessions are not persisted yet.


