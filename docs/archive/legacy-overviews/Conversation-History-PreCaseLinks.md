# Private conversation history

CampusFind provides signed-in users with private one-to-one and group conversations. New threads are available at `/messages`; each thread stores every message in send order and keeps an immutable membership list.

## API

All endpoints require a valid CampusFind bearer token. The API allows USER, OFFICER, and ADMIN accounts to use conversations.

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/api/conversations` | List conversations where the signed-in user is a member. |
| `POST` | `/api/conversations` | Create a thread with up to nine active participants and save its first message. |
| `GET` | `/api/conversations/{publicId}` | Read the full message history for a member thread. |
| `POST` | `/api/conversations/{publicId}/messages` | Append a message to a member thread. |

Create request example:

```json
{
  "participantEmails": ["officer@campusfind.edu"],
  "message": "I have a question about my item report."
}
```

Reply request example:

```json
{
  "body": "I can help with that."
}
```

## Retained member roles

The database saves a role snapshot when a participant joins and another snapshot with each message. A later role change therefore does not rewrite earlier history. Only thread participants can read or reply; an administrator who is not a participant does not receive automatic access.

Messages cannot be edited or removed through the API, and members cannot be added after creation. CampusFind did not have a chat store before this feature, so there are no older CampusFind threads to import.

For a new database, run `database/00_COMPLETE_SETUP.sql`. For an existing database, review and run `database/15_create_conversations.sql` after backing up the database.
