package databinding.bug.demo

import grails.testing.web.controllers.ControllerUnitTest
import spock.lang.Specification

class MyDomainControllerSpec extends Specification implements ControllerUnitTest<MyDomainController> {

    void "bindData should NOT bind id when domain extends a @DirtyCheck abstract base class"() {
        given:
            params.id = '99'
            params.name = 'test'

        when:
            request.method = 'POST'
            controller.save()

        then: "id should be null — this assertion FAILS, demonstrating the bug"
            response.text == 'id=null'
    }
}
