package io.github.trysac.contract_testing_pact

private const val MAX_MESSAGE = 200

/**
 * Base error of the library. [code] is a stable machine-readable identifier
 * (`USAGE`, `IO`, `TOO_LARGE`, `TOO_MANY_FILES`, `INVALID_JSON`, `TOO_DEEP`).
 */
public class PactReviewException(
    public val code: String,
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message.take(MAX_MESSAGE), cause)
