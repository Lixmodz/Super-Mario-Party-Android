#include <jni.h>

extern "C"
JNIEXPORT jstring JNICALL
Java_com_lixmodz_supermarioparty_MainActivity_nativeStatus(
        JNIEnv* env,
        jobject /* this */) {
    return env->NewStringUTF("JNI bridge loaded successfully.");
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_lixmodz_supermarioparty_MainActivity_nativeArchitecture(
        JNIEnv* env,
        jobject /* this */) {
#if defined(__aarch64__)
    return env->NewStringUTF("arm64-v8a (AArch64)");
#elif defined(__x86_64__)
    return env->NewStringUTF("x86_64");
#elif defined(__arm__)
    return env->NewStringUTF("armeabi-v7a");
#else
    return env->NewStringUTF("unknown native ABI");
#endif
}


#define VK_USE_PLATFORM_ANDROID_KHR
#include <vulkan/vulkan.h>
#include <sstream>
#include <vector>

extern "C"
JNIEXPORT jstring JNICALL
Java_com_lixmodz_supermarioparty_MainActivity_nativeVulkanProbe(
        JNIEnv* env,
        jobject /* this */) {
    uint32_t instanceVersion = VK_API_VERSION_1_0;
    auto enumerateVersion = reinterpret_cast<PFN_vkEnumerateInstanceVersion>(
            vkGetInstanceProcAddr(VK_NULL_HANDLE, "vkEnumerateInstanceVersion"));
    if (enumerateVersion != nullptr) {
        VkResult versionResult = enumerateVersion(&instanceVersion);
        if (versionResult != VK_SUCCESS) {
            return env->NewStringUTF("Vulkan loader found, but API version query failed.");
        }
    }

    VkApplicationInfo appInfo{};
    appInfo.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    appInfo.pApplicationName = "Super Mario Party Android diagnostics";
    appInfo.apiVersion = instanceVersion;

    VkInstanceCreateInfo createInfo{};
    createInfo.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    createInfo.pApplicationInfo = &appInfo;

    VkInstance instance = VK_NULL_HANDLE;
    VkResult createResult = vkCreateInstance(&createInfo, nullptr, &instance);
    if (createResult != VK_SUCCESS) {
        std::ostringstream error;
        error << "Vulkan loader present; vkCreateInstance failed (VkResult "
              << static_cast<int>(createResult) << ").";
        return env->NewStringUTF(error.str().c_str());
    }

    uint32_t physicalCount = 0;
    VkResult countResult = vkEnumeratePhysicalDevices(instance, &physicalCount, nullptr);
    if (countResult != VK_SUCCESS || physicalCount == 0) {
        vkDestroyInstance(instance, nullptr);
        return env->NewStringUTF("Vulkan instance created, but no physical GPU was enumerated.");
    }

    std::vector<VkPhysicalDevice> devices(physicalCount);
    VkResult devicesResult = vkEnumeratePhysicalDevices(instance, &physicalCount, devices.data());
    if (devicesResult != VK_SUCCESS) {
        vkDestroyInstance(instance, nullptr);
        return env->NewStringUTF("Vulkan GPU enumeration failed.");
    }

    std::ostringstream report;
    report << "Vulkan loader/API: "
           << VK_VERSION_MAJOR(instanceVersion) << "."
           << VK_VERSION_MINOR(instanceVersion) << "."
           << VK_VERSION_PATCH(instanceVersion)
           << "\nPhysical devices: " << physicalCount;

    for (uint32_t i = 0; i < physicalCount; ++i) {
        VkPhysicalDeviceProperties properties{};
        vkGetPhysicalDeviceProperties(devices[i], &properties);
        report << "\nGPU " << (i + 1) << ": " << properties.deviceName
               << "\nGPU API: " << VK_VERSION_MAJOR(properties.apiVersion) << "."
               << VK_VERSION_MINOR(properties.apiVersion) << "."
               << VK_VERSION_PATCH(properties.apiVersion)
               << "\nVendor ID: " << properties.vendorID
               << " • Device ID: " << properties.deviceID;
    }

    vkDestroyInstance(instance, nullptr);
    return env->NewStringUTF(report.str().c_str());
}


#include <android/native_window_jni.h>

extern "C"
JNIEXPORT jstring JNICALL
Java_com_lixmodz_supermariaparty_MainActivity_nativeSurfaceProbe(
        JNIEnv* env,
        jobject /* this */,
        jobject surfaceObject) {
    if (surfaceObject == nullptr) {
        return env->NewStringUTF("No Android Surface was supplied.");
    }

    ANativeWindow* window = ANativeWindow_fromSurface(env, surfaceObject);
    if (window == nullptr) {
        return env->NewStringUTF("Android could not provide an ANativeWindow.");
    }

    const char* extensions[] = {
        VK_KHR_SURFACE_EXTENSION_NAME,
        VK_KHR_ANDROID_SURFACE_EXTENSION_NAME
    };

    VkApplicationInfo appInfo{};
    appInfo.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    appInfo.pApplicationName = "Mario Party Superstars Vulkan surface test";
    appInfo.apiVersion = VK_API_VERSION_1_0;

    VkInstanceCreateInfo instanceInfo{};
    instanceInfo.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    instanceInfo.pApplicationInfo = &appInfo;
    instanceInfo.enabledExtensionCount = 2;
    instanceInfo.ppEnabledExtensionNames = extensions;

    VkInstance instance = VK_NULL_HANDLE;
    VkResult result = vkCreateInstance(&instanceInfo, nullptr, &instance);
    if (result != VK_SUCCESS) {
        ANativeWindow_release(window);
        std::ostringstream msg;
        msg << "Could not create Vulkan surface-test instance (VkResult "
            << static_cast<int>(result) << ").";
        return env->NewStringUTF(msg.str().c_str());
    }

    VkAndroidSurfaceCreateInfoKHR surfaceInfo{};
    surfaceInfo.sType = VK_STRUCTURE_TYPE_ANDROID_SURFACE_CREATE_INFO_KHR;
    surfaceInfo.window = window;

    VkSurfaceKHR surface = VK_NULL_HANDLE;
    result = vkCreateAndroidSurfaceKHR(instance, &surfaceInfo, nullptr, &surface);
    if (result != VK_SUCCESS) {
        vkDestroyInstance(instance, nullptr);
        ANativeWindow_release(window);
        std::ostringstream msg;
        msg << "Vulkan instance works, but Android surface creation failed (VkResult "
            << static_cast<int>(result) << ").";
        return env->NewStringUTF(msg.str().c_str());
    }

    uint32_t gpuCount = 0;
    result = vkEnumeratePhysicalDevices(instance, &gpuCount, nullptr);
    if (result != VK_SUCCESS || gpuCount == 0) {
        vkDestroySurfaceKHR(instance, surface, nullptr);
        vkDestroyInstance(instance, nullptr);
        ANativeWindow_release(window);
        return env->NewStringUTF("Surface created, but no Vulkan GPU was enumerated.");
    }

    std::vector<VkPhysicalDevice> gpus(gpuCount);
    result = vkEnumeratePhysicalDevices(instance, &gpuCount, gpus.data());
    if (result != VK_SUCCESS) {
        vkDestroySurfaceKHR(instance, surface, nullptr);
        vkDestroyInstance(instance, nullptr);
        ANativeWindow_release(window);
        return env->NewStringUTF("Surface created, but GPU enumeration failed.");
    }

    std::ostringstream report;
    report << "Android Vulkan surface: CREATED";
    bool foundPresentQueue = false;

    for (uint32_t g = 0; g < gpuCount; ++g) {
        VkPhysicalDeviceProperties props{};
        vkGetPhysicalDeviceProperties(gpus[g], &props);
        uint32_t familyCount = 0;
        vkGetPhysicalDeviceQueueFamilyProperties(gpus[g], &familyCount, nullptr);
        std::vector<VkQueueFamilyProperties> families(familyCount);
        vkGetPhysicalDeviceQueueFamilyProperties(gpus[g], &familyCount, families.data());

        report << "\\nGPU: " << props.deviceName;
        for (uint32_t q = 0; q < familyCount; ++q) {
            VkBool32 supported = VK_FALSE;
            VkResult supportResult = vkGetPhysicalDeviceSurfaceSupportKHR(
                gpus[g], q, surface, &supported);
            if (supportResult == VK_SUCCESS && supported == VK_TRUE &&
                (families[q].queueFlags & VK_QUEUE_GRAPHICS_BIT) != 0) {
                foundPresentQueue = true;
                report << "\\nGraphics + presentation queue: FOUND (family " << q << ")";
                break;
            }
        }

        uint32_t formatCount = 0;
        VkResult formatResult = vkGetPhysicalDeviceSurfaceFormatsKHR(
            gpus[g], surface, &formatCount, nullptr);
        if (formatResult == VK_SUCCESS) {
            report << "\\nSurface formats: " << formatCount;
        }
    }

    report << "\\nSwapchain rendering: NOT YET IMPLEMENTED";
    report << "\\nPresentation queue: " << (foundPresentQueue ? "SUPPORTED" : "NOT FOUND");

    vkDestroySurfaceKHR(instance, surface, nullptr);
    vkDestroyInstance(instance, nullptr);
    ANativeWindow_release(window);
    return env->NewStringUTF(report.str().c_str());
}
