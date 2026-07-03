# Ownable Exception Codes

This document lists all coded Ownable exceptions currently thrown by the library.

Source of truth for code values: `ownable-core/src/main/java/io/github/madamanu/ownable/core/exception/ErrorCodes.java`.

Exception hierarchy:
- `OwnableFailureException` (base)
- `OwnableFailedToValidateException`
- `OwnableFailedToConfigureException`
- `OwnableInvalidPipelineStateException`

| Code                                          | Exception Type                         | When It Happens                                                                                 | Possible Remediation                                                                                             |
|-----------------------------------------------|----------------------------------------|-------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------|
| `UNSUPPORTED_ACTION`                          | `OwnableFailedToValidateException`     | An unsupported action string is parsed (for example, not `READ`, `CREATE`, `UPDATE`, `DELETE`). | Validate input action values before calling parsing logic; use one of the supported actions.                     |
| `BLANK_OWNER_ID`                              | `OwnableFailedToValidateException`     | A blank owner ID value is used to create an `OwnerId`.                                          | Ensure owner identifiers are non-null and non-blank before constructing `OwnerId`.                               |
| `RESOURCE_NOT_LOADED_BEFORE_OWNER_RESOLUTION` | `OwnableInvalidPipelineStateException` | Owner resolution executes before the resource is loaded into the authorization context.         | Keep pipeline order as `ResourceLoadStep` -> `OwnerResolutionStep` -> `OwnershipVerificationStep`.               |
| `CURRENT_SUBJECT_NOT_PROVIDED`                | `OwnableInvalidPipelineStateException` | Ownership verification runs without a current authenticated subject in context.                 | Ensure `AuthorizationEngine.check(...)` receives a valid authenticated `SubjectContext`.                         |
| `RESOURCE_OWNER_ID_NOT_RESOLVED`              | `OwnableInvalidPipelineStateException` | Ownership verification runs before resource owner ID is resolved.                               | Keep `OwnerResolutionStep` in the pipeline before `OwnershipVerificationStep`.                                   |
| `RESOURCE_RESOLVER_NOT_REGISTERED`            | `OwnableFailedToConfigureException`    | No `ResourceResolver` is registered for the `@Permit(resource=...)` type.                       | Register a `ResourceResolver<T>` bean for that resource type or verify auto-registration.                        |
| `OWNERSHIP_CONTEXT_NOT_RESOLVED`              | `OwnableFailedToConfigureException`    | Spring Security principal cannot be mapped to an Ownable `SubjectContext`.                      | Make principal implement `OwnablePrincipal` or register a `PrincipalOwnershipResolver<T>`.                       |
| `RESOURCE_ID_NOT_EXTRACTED`                   | `OwnableFailedToConfigureException`    | `@Permit` interception cannot extract resource ID from method arguments.                        | Ensure the ID is present in method parameters and set `@Permit(param = "...")` when auto-detection is ambiguous. |

## Notes

- Code format uses descriptive, condition-focused names so failures are self-explanatory at a glance.
- Access-denied outcomes from authorization decisions are still surfaced as Spring Security `AccessDeniedException` at
  the HTTP boundary.

