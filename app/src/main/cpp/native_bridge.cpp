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
