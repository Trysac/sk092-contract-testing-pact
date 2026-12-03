package io.github.trysac.contract_testing_pact

/** Inert sample contracts and sources for the tests; data only, never executed. */
internal object Fixtures {
    const val ORDER = "package app\n\nclass Order(val id: Int, val name: String)\n"
    const val VERIFY =
        "@Provider(\"orders-api\")\nclass OrdersVerificationTest {\n" +
            "    fun verify(context: PactVerificationContext) {}\n}\n"

    fun j(text: String): String = text.replace('\'', '"')

    fun inter(
        desc: String = "get order",
        state: Boolean = true,
        status: Int = 200,
        body: String = "{'id':1,'name':'x'}",
        rules: String = "{'body':{'$.id':{'matchers':[{'match':'type'}]}}}",
    ): String {
        val st = if (state) "'providerStates':[{'name':'order 1 exists'}]," else ""
        val text =
            "{'description':'$desc',$st'request':{'method':'GET','path':'/orders/1'}," +
                "'response':{'status':$status,'body':$body,'matchingRules':$rules}}"
        return j(text)
    }

    fun notFound(): String = inter(desc = "missing order", status = 404, body = "{}", rules = "{}")

    fun pact(vararg interactions: String): String =
        j("{'consumer':{'name':'web'},'provider':{'name':'orders-api'},'interactions':[") +
            interactions.joinToString(",") + "]}"

    fun base(
        contract: String = pact(inter(), notFound()),
        verifier: Boolean = true,
    ): Map<String, String> {
        val files = mutableMapOf("contracts/web-orders-api.pact.json" to contract, "src/Order.kt" to ORDER)
        if (verifier) files["src/Verify.kt"] = VERIFY
        return files
    }
}
