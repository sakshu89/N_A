// The prebuilt Cactus static library references std::__ndk1::bad_function_call,
// whose key function is not emitted by the NDK 23 libc++ we link on CI.
// Define it here so the JNI .so links; it is only used on an error path inside
// the vendor library and matches the standard signature.
#include <functional>
#include <exception>

namespace std {
namespace __ndk1 {

bad_function_call::~bad_function_call() _NOEXCEPT {}

} // namespace __ndk1
} // namespace std
