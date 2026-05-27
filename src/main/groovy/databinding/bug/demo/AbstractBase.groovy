package databinding.bug.demo

import grails.gorm.dirty.checking.DirtyCheck
import groovy.transform.CompileStatic

@DirtyCheck
@CompileStatic
abstract class AbstractBase {
    String name
}
