# commons

Shared library (package `com.gec.commons`) of the multi-module build.

Used by:
- `api-lancamentos`
- `change-feed`
- `worker`

Both applications get it with `implementation project(':commons')`. Change the code in one
place here, and both applications get the change.
