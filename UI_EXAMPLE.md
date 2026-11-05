Handle command with edge cases properly

/book - Title + Booking
/help - Title + Help
/start - /help
/my - MyTickets
/create_desk - CreateMyDesk
/desk - ControlMyDesk
/admin_delete_all - Delete All Data from the server

Title:
```
👋 Welcome to Service Pro Queue!
```

Booking: (sort by newest created)
```
Choose which "desk" you would like to join the queue for.

List of desks (current page/next page | total count)
- List of Buttons with desk name
- Button Prev | Buttons next
```

After choosing desk in Booking: (example - earliest available date for registration, and next slot after it in format "11.01 (1 November); 11.02 (2 November)")
```
You would like to sign up for a slot at "desk name".
| Working hours: "start" – "end"
| Slot duration: "slot duration"
| Please select the date for which you would like to book an appointment. Example: ("example")
```

After chosing date in Booking: (example - earliest available time slot for registration, and next slot after it)
```
You would like to sign up for a slot at "desk name".
| Working hours: "start" – "end"
| Slot duration: "slot duration"
| Please specify the time you would like to sign up for. Example: ("example")
```

MyTickets:
- List of tickets
```
Ticket #T-1
Desk: "desk name"  
Registered time: 14:00 2026-11-03
Estimated time for arrival: 2026-11-03 
```

CreateMyDesk:
```
Usage: /create_desk <name> [opening hour - closing hour] [slot duration in minutes] [max wait time in minutes] 
Example: /create_desk Consultation 9:00-18:00 15 20
```

ControlMyDesk:
```
Desk control panel: "desk name"  
| Working hours: "start" – "end"
| Slot duration: "slot duration"
| Max wait time: "max wait time"

Buttons
- Call Next | Start Serving
- End Serving | Add Delay
- Queue board | Delete desk
```

QueueBoard:
```
Live Queue Board: "desk name"

`T-1 00:00` Name (@username) (status)
`T-2 00:30` Name (@username)
`T-3 01:00` Name (@username)
```