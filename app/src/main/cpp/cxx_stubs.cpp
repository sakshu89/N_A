// The prebuilt libcactus.a was linked against an older libc++ that emitted
// std::__ndk1::bad_function_call's vtable and destructor out of line. NDK 25's
// libc++_shared.so does not export them, so dlopen of libcactus_jni.so failed
// with:
//   cannot locate symbol "_ZTVNSt6__ndk117bad_function_callE"
//
// Provide the missing symbols here. They are only used on the vendor library's
// error path, but the dynamic linker resolves them eagerly when the .so loads.
#include <cstddef>
#include <new>

extern "C" {

// Complete-object destructor: bad_function_call adds no state to std::exception.
void an_bad_function_call_dtor(void*) asm("_ZNSt6__ndk117bad_function_callD1Ev");
void an_bad_function_call_dtor(void*) {}

// Deleting destructor.
void an_bad_function_call_delete(void* self) asm("_ZNSt6__ndk117bad_function_callD0Ev");
void an_bad_function_call_delete(void* self) {
    ::operator delete(self);
}

// const char* what() const noexcept
const char* an_bad_function_call_what(const void*) asm("_ZNKSt6__ndk117bad_function_call4whatEv");
const char* an_bad_function_call_what(const void*) {
    return "bad_function_call";
}

// Typeinfo is emitted weak by the vendor objects; reference it so the vtable
// below points at the real type.
extern const char an_bad_function_call_typeinfo[] asm("_ZTINSt6__ndk117bad_function_callE");

struct BadFunctionCallVtable {
    std::ptrdiff_t offsetToTop;
    const void* typeinfo;
    void (*destructor)(void*);
    void (*deletingDestructor)(void*);
    const char* (*what)(const void*);
};

BadFunctionCallVtable an_bad_function_call_vtable
    asm("_ZTVNSt6__ndk117bad_function_callE") = {
        0,
        reinterpret_cast<const void*>(an_bad_function_call_typeinfo),
        an_bad_function_call_dtor,
        an_bad_function_call_delete,
        an_bad_function_call_what,
};

} // extern "C"
