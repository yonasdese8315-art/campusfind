# Case Conversations

CampusFind conversations are private threads attached to one claim or one item report. They are not opened by entering another user's email.

## Workflow

- An OFFICER starts a thread from a claim for the claimant, or from a found report for the finder.
- The thread contains only that officer and the claimant or finder.
- An existing open thread for the same case is reused.
- Other signed-in users can list and reply to threads where they are members.
- Finder and claimant do not gain access to one another's separate case conversations.
- Participant details in responses are limited to full name and role. Contact information is not returned.
- Messages are blocked after a claim is rejected or a case is rejected, closed, or returned. Members can still read the conversation history.

## API

All conversation endpoints require authentication. Creating a conversation requires OFFICER.

| Method | Path | Purpose |
|---|---|---|
| GET | /api/conversations | List the current user's conversations. |
| POST | /api/conversations | OFFICER creates a case thread and sends its first message. |
| GET | /api/conversations/{publicId} | Read a member conversation and its history. |
| POST | /api/conversations/{publicId}/messages | Send a reply as a conversation member. |

The create request uses one public UUID and a message:

    { "claimId": "claim-public-uuid", "message": "Please describe the identifying mark." }

or:

    { "itemReportId": "report-public-uuid", "message": "I have a question about where the item was found." }

Do not provide both case identifiers. The database check added by migration 16 requires exactly one case link.

A member can read history after sending is closed. Conversation records and case links are created by database migrations 15 and 16. See [Database Setup](Database-Setup.md).
