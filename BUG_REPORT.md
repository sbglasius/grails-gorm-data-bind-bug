# Bug Report — `bindData` incorrectly binds `id` when domain class extends a `@DirtyCheck` abstract base class

> Use the fields below when filing at https://github.com/apache/grails-core/issues/new?template=bug_report.yaml

---

## Expected Behavior

When calling `bindData(domainObject, params)` on a GORM domain class, the `id` property should
**not** be bound from the input, as documented in the Grails Data Binding guide:

> The "id" and "version" properties of a domain class are never bound by default.

---

## Actual Behaviour

When the domain class extends an abstract class located in `src/main/groovy/` that is annotated
with `@DirtyCheck`, the `id` property **is** bound from the input.

The failing test in this project demonstrates it:

```
Condition not satisfied:

response.text == 'id=null'
|        |    |
|        |    false
|        id=99
```

`params.id = '99'` was silently applied to the new domain object.

---

## Steps To Reproduce

1. Create an abstract class in `src/main/groovy/` annotated with `@DirtyCheck`:

```groovy
// src/main/groovy/databinding/bug/demo/AbstractBase.groovy
package databinding.bug.demo

import grails.gorm.dirty.checking.DirtyCheck
import groovy.transform.CompileStatic

@DirtyCheck
@CompileStatic
abstract class AbstractBase {
    String name
}
```

2. Create a domain class in `grails-app/domain/` extending that abstract class:

```groovy
// grails-app/domain/databinding/bug/demo/MyDomain.groovy
package databinding.bug.demo

class MyDomain extends AbstractBase {
    static constraints = {
        name nullable: false
    }
}
```

3. In a controller action call `bindData` with params that include an `id`:

```groovy
def domain = new MyDomain()
bindData(domain, params)   // params contains id='99'
assert domain.id == null   // FAILS — domain.id is 99
```

4. Run `grails test-app` — the single test in this project fails, proving the bug.

---

## Root Cause

`@DirtyCheck` on `AbstractBase` causes GORM's `DirtyCheckingTransform` to implement the
`DirtyCheckable` trait on `AbstractBase`, which injects `id` and `version` as concrete fields into
the compiled class — even though `AbstractBase` is not itself a domain class.

When `DefaultASTDatabindingHelper` builds the `$defaultDatabindingWhiteList` for `AbstractBase`,
`GrailsASTUtils.isDomainClass()` returns `false` (the file is in `src/main/groovy/`, not
`grails-app/domain/`). Because `isDomainClass` is `false`, `shouldFieldBeInWhiteList` skips the
`DOMAIN_CLASS_PROPERTIES_TO_EXCLUDE_BY_DEFAULT` check entirely (the `else if (isDomainClass)`
branch). As a result, `id` and `version` are included in `AbstractBase`'s whitelist.

When `DefaultASTDatabindingHelper` subsequently processes `MyDomain`, it inherits `AbstractBase`'s
whitelist into `bindablePropertyNames`. The field loop then checks:

```java
if (bindablePropertyNames.contains(fieldName)
        || shouldFieldBeInWhiteList(fieldNode, fieldsInTransientsList, isDomainClass)) {}
```

Because `id` is already in `bindablePropertyNames`, the `||` short-circuits and
`shouldFieldBeInWhiteList` — which would correctly return `false` for `id` on a domain class —
is never consulted. `id` and `version` are therefore included in `MyDomain.$defaultDatabindingWhiteList`.

---

## Workaround

Exclude `id` explicitly until the bug is fixed:

```groovy
bindData(domainObject, params, [exclude: ['id']])
```

---

## Environment Information

- Operating System: Linux
- JDK Version: 17

---

## Example Application

This repository — run `grails test-app` to see the single failing test.

---

## Version

7.1.1
