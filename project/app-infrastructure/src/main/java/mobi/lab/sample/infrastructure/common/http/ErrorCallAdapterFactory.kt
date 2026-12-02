package mobi.lab.sample.infrastructure.common.http

import kotlinx.coroutines.CancellationException
import retrofit2.Call
import retrofit2.CallAdapter
import retrofit2.Callback
import retrofit2.HttpException
import retrofit2.Invocation
import retrofit2.Response
import retrofit2.Retrofit
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType
import kotlin.coroutines.Continuation

/**
 * Retrofit [CallAdapter.Factory] that intercepts [Call] adapters (including those synthesized by
 * Retrofit for Kotlin `suspend` endpoints) and maps HTTP and network failures through
 * [ErrorTransformer] into domain exceptions.
 *
 * - Unsuccessful HTTP responses are transformed via [ErrorTransformer], unless the `suspend`
 *   endpoint explicitly returns [Response] (`Response<T>`).
 * - Network failures are transformed via [ErrorTransformer].
 * - Cancelled calls and [CancellationException] are never transformed, preserving structured
 *   concurrency.
 */
internal class ErrorCallAdapterFactory private constructor(private val errorTransformer: ErrorTransformer) : CallAdapter.Factory() {

    override fun get(returnType: Type, annotations: Array<Annotation>, retrofit: Retrofit): CallAdapter<*, *>? {
        if (getRawType(returnType) != Call::class.java) {
            return null
        }
        val delegate = retrofit.nextCallAdapter(this, returnType, annotations)
        return ErrorCallAdapter(delegate, errorTransformer)
    }

    companion object {
        fun create(errorTransformer: ErrorTransformer): CallAdapter.Factory = ErrorCallAdapterFactory(errorTransformer)
    }

    private class ErrorCallAdapter<R>(private val delegate: CallAdapter<R, *>, private val errorTransformer: ErrorTransformer) :
        CallAdapter<R, Any> {

        override fun responseType(): Type = delegate.responseType()

        @Suppress("UNCHECKED_CAST")
        override fun adapt(call: Call<R>): Any {
            val adapted = delegate.adapt(call)
            return if (adapted is Call<*>) {
                ErrorTransformingCall(adapted as Call<R>, errorTransformer)
            } else {
                adapted
            }
        }
    }

    private class ErrorTransformingCall<R>(private val delegate: Call<R>, private val errorTransformer: ErrorTransformer) : Call<R> by delegate {

        override fun enqueue(callback: Callback<R>) {
            delegate.enqueue(
                object : Callback<R> {
                    override fun onResponse(call: Call<R>, response: Response<R>) {
                        if (!response.isSuccessful && !wantsRawResponse(call)) {
                            callback.onFailure(
                                this@ErrorTransformingCall,
                                errorTransformer.transform(HttpException(response)),
                            )
                        } else {
                            callback.onResponse(this@ErrorTransformingCall, response)
                        }
                    }

                    override fun onFailure(call: Call<R>, t: Throwable) {
                        val failure = if (call.isCanceled || t is CancellationException) {
                            t
                        } else {
                            errorTransformer.transform(t)
                        }
                        callback.onFailure(this@ErrorTransformingCall, failure)
                    }
                },
            )
        }

        override fun execute(): Response<R> {
            val response = try {
                delegate.execute()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (isCanceled) {
                    throw error
                }
                throw errorTransformer.transform(error)
            }
            if (!response.isSuccessful && !wantsRawResponse(this)) {
                throw errorTransformer.transform(HttpException(response))
            }
            return response
        }

        override fun clone(): Call<R> = ErrorTransformingCall(delegate.clone(), errorTransformer)

        @Suppress("ReturnCount")
        private fun wantsRawResponse(call: Call<R>): Boolean {
            val method = call.request().tag(Invocation::class.java)?.method() ?: return false
            val lastParam = method.genericParameterTypes.lastOrNull() as? ParameterizedType ?: return false
            if (getRawType(lastParam) != Continuation::class.java) {
                return false
            }
            val continuationArg = lastParam.actualTypeArguments.firstOrNull() ?: return false
            val responseType = (continuationArg as? WildcardType)?.lowerBounds?.firstOrNull() ?: continuationArg
            return getRawType(responseType) == Response::class.java
        }
    }
}
