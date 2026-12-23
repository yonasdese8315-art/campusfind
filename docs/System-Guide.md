# System Guide

## Architecture

The Spring Boot backend uses feature packages with controllers, services, repositories, entities and DTOs. Vue 3 uses Vue Router, state stores and an API service layer. SQL Server stores application records.

## Users and permissions

User types STUDENT, STAFF, GUEST and EXTERNAL describe affiliation. Roles USER, OFFICER and ADMIN control access. Registration assigns USER. Administrators manage accounts, roles, catalogs and audit records. Officers review reports and claims and record handovers. Authorization is enforced by the backend.

## Core workflow

1. A user reports a lost or found item. The finder is the reporter of a found item, not its owner.
2. An officer reviews a found report and records office receipt when applicable. Only eligible approved found reports can be claimed.
3. A different user submits a claim with private ownership evidence. A lost report or suggested match does not prove ownership.
4. An officer reviews evidence, requests more information when needed, and approves or rejects the claim. Competing claims cannot both be approved.
5. An officer verifies identity and records physical release separately. The item becomes RETURNED after release.

Public item responses hide private verification details. Claim evidence is restricted to authorized users. Notifications report relevant status changes, and audit and history records track actions.

## Case conversations

An officer starts a conversation with the claimant or finder using a claim or report public ID. The thread is private to its members and an open case thread is reused. Replies stop when the case closes; members can still read history. Conversation responses expose only participant name and role.

## Password recovery

The backend supports single-use reset links with a 15-minute lifetime and an email code flow. OTP_EXPIRY_SECONDS defaults to 50 seconds. Configure mail delivery for real users. See [Getting Started](Getting-Started.md) for the local development link restriction.

## Team responsibilities

| Member | Recorded area |
|---|---|
| Yonas Dessie | Backend users, authentication, security and audit |
| Biruk Endegena | Frontend |
| Addisu Aschale | Backend items, categories, locations, images, history and matching |
| Amanuel Assefa | Frontend |
| Eyob Assefa | Backend claims, handovers and notifications |

These are the recorded project assignments. The backend shares user, role and audit components across features.
