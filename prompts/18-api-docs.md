# API documentation: Swagger + JSDoc (improvement)

**Approved on:** _pending team approval_
**Approved by:** _pending — approve in the PR of `feature/api-docs`_
**Used for:** support while documenting the REST API with Swagger (springdoc-openapi) and the frontend with JSDoc.

## Prompt

Initial prompt:

```
I'm going to add the "Documentation (Swagger, JSDocs etc.)" improvement in a new branch "feature/api-docs" created
from main. Based on AGENTS.md, docs/architecture.md and docs/decisions.md, help me check how to add Swagger to the
Spring Boot 3.3 backend without breaking the hexagonal structure, the security chain or the Docker build, and how to
document the frontend API calls.
```

Support requested during the session:

```
- Which springdoc version works with Spring Boot 3.3? Check that Swagger UI also loads with the prod profile, where
  the static path pattern is /media/**.
- Review how to describe the JSESSIONID session in OpenAPI so the protected endpoints can be tried from Swagger UI.
- The logout is handled by Spring Security, not by a controller: how can it appear in the docs?
- Help me write the @Operation / @ApiResponse texts per endpoint and check they match the real status codes and
  limits in the domain (title, tags, comment length, file sizes).
- Swagger lists every exception handler on every endpoint: how do I show only the real responses of each one?
- Review the JSDoc I'm adding to the API clients and hooks (@param, @returns, @throws).
- Help me write the test for the docs and review docs/api.md, the decision (D30) and the project status.
```

## Notes

* Result: decision D30 in `docs/decisions.md`, overview in `docs/api.md`; branch `feature/api-docs`.
* When `feature/video-likes` is merged, `VideoLikesController` needs the same annotations.
