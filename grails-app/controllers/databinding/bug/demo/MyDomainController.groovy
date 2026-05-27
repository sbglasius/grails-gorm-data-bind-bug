package databinding.bug.demo

class MyDomainController {
    def save() {
        def domain = new MyDomain()
        bindData(domain, params)
        render "id=${domain.id}"
    }
}
