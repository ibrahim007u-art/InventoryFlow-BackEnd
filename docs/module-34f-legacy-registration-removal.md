# Module 34F — Legacy Registration Removal

## Status

**COMPLETED**

Module 34F removed the legacy direct account-registration flow and established invitation-only account creation for tenant users.

---

## Objective

The purpose of Module 34F was to prevent users or frontend clients from directly creating accounts with arbitrary roles, Shops, or account statuses.

The final account-creation policy is:

| Account role | Authorized creation path |
|---|---|
| PLATFORM_ADMIN | Secure application bootstrap |
| OWNER | Approved owner-onboarding workflow |
| ADMIN | Team invitation acceptance |
| STAFF | Team invitation acceptance |

Public self-registration is not supported.

---

## Removed legacy functionality

The following legacy registration components were removed:

- `POST /api/auth/register`
- `AuthController.register(...)`
- `AuthService.register(...)`
- legacy role-normalization logic
- `RegisterRequest`
- `RegisterResponse`
- `InvalidRoleException`
- legacy registration security matcher
- obsolete exception-handler references

The legacy registration flow previously allowed an authenticated ADMIN to directly create ADMIN or STAFF accounts.

That flow is no longer available.

---

## Approved account-creation services

Only the following production components create new `AppUser` objects:

### PlatformAdminBootstrap

Creates the initial platform administrator.

Security policy:

- role is forced to `PLATFORM_ADMIN`
- status is forced to `ACTIVE`
- Shop is `null`
- bootstrap is disabled by default
- credentials come from environment-backed configuration
- an existing configured email prevents duplicate creation

### PlatformOwnerOnboardingService

Creates an OWNER account after an onboarding request is approved.

Security policy:

- role is forced to `OWNER`
- status begins as `PENDING_ACTIVATION`
- Shop is created by the backend
- owner identity comes from the approved onboarding request
- frontend clients cannot select role, Shop, or account status

### TeamInvitationAcceptanceService

Creates ADMIN or STAFF accounts from valid team invitations.

Security policy:

- name comes from the invitation
- email comes from the invitation and is normalized
- role comes from the validated invitation
- Shop comes from the invitation
- status is forced to `PENDING_ACTIVATION`
- password is encoded before persistence
- token version begins at `0`
- failed login attempts begin at `0`
- lock timestamp begins as `null`
- last login timestamp begins as `null`

The client supplies only:

- invitation token
- new password
- password confirmation

---

## Team invitation integrity rules

A team invitation is accepted only when:

- the raw token resolves to a stored token hash
- the invitation exists
- the invitation status is `PENDING`
- the invitation has not expired
- the invitation has not already created a user
- the invitation role is `ADMIN` or `STAFF`
- the inviter is an authorized `OWNER` or `ADMIN`
- ADMIN invitations originate only from an OWNER
- invitation Shop and inviter Shop are identical
- invited name and email are present
- the invited email does not already belong to an account

After successful acceptance:

- invitation status becomes `ACCEPTED`
- `acceptedAt` is populated
- `createdUser` links to the newly created account
- `declinedAt` is cleared
- `cancelledAt` is cleared

---

## Public DTO security boundary

`AcceptTeamInvitationRequest` contains only:

```text
token
newPassword
confirmNewPassword