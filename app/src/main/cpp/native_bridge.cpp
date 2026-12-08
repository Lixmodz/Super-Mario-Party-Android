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
#include <string>
#include <algorithm>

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


extern "C"
JNIEXPORT jstring JNICALL
Java_com_lixmodz_supermarioparty_MainActivity_nativeRenderFrame(
        JNIEnv* env, jobject /* this */, jobject surfaceObject) {
    auto resultText = [&](const std::string& value) {
        return env->NewStringUTF(value.c_str());
    };
    if (surfaceObject == nullptr) return resultText("ERROR: Android Surface is null.");

    ANativeWindow* window = ANativeWindow_fromSurface(env, surfaceObject);
    if (window == nullptr) return resultText("ERROR: Could not obtain ANativeWindow.");

    VkInstance instance = VK_NULL_HANDLE;
    VkSurfaceKHR surface = VK_NULL_HANDLE;
    VkDevice device = VK_NULL_HANDLE;
    VkSwapchainKHR swapchain = VK_NULL_HANDLE;
    VkRenderPass renderPass = VK_NULL_HANDLE;
    VkCommandPool commandPool = VK_NULL_HANDLE;
    VkSemaphore imageAvailable = VK_NULL_HANDLE;
    VkSemaphore renderFinished = VK_NULL_HANDLE;
    std::vector<VkImageView> imageViews;
    std::vector<VkFramebuffer> framebuffers;
    std::vector<VkCommandBuffer> commandBuffers;
    VkQueue queue = VK_NULL_HANDLE;
    std::string error;

    auto cleanup = [&]() {
        if (device != VK_NULL_HANDLE) vkDeviceWaitIdle(device);
        if (device != VK_NULL_HANDLE) {
            if (imageAvailable != VK_NULL_HANDLE) vkDestroySemaphore(device, imageAvailable, nullptr);
            if (renderFinished != VK_NULL_HANDLE) vkDestroySemaphore(device, renderFinished, nullptr);
            for (VkFramebuffer fb : framebuffers) vkDestroyFramebuffer(device, fb, nullptr);
            if (commandPool != VK_NULL_HANDLE) vkDestroyCommandPool(device, commandPool, nullptr);
            if (renderPass != VK_NULL_HANDLE) vkDestroyRenderPass(device, renderPass, nullptr);
            for (VkImageView view : imageViews) vkDestroyImageView(device, view, nullptr);
            if (swapchain != VK_NULL_HANDLE) vkDestroySwapchainKHR(device, swapchain, nullptr);
            vkDestroyDevice(device, nullptr);
        }
        if (surface != VK_NULL_HANDLE && instance != VK_NULL_HANDLE)
            vkDestroySurfaceKHR(instance, surface, nullptr);
        if (instance != VK_NULL_HANDLE) vkDestroyInstance(instance, nullptr);
        ANativeWindow_release(window);
    };

    const char* instanceExtensions[] = {
        VK_KHR_SURFACE_EXTENSION_NAME,
        VK_KHR_ANDROID_SURFACE_EXTENSION_NAME
    };
    VkApplicationInfo appInfo{};
    appInfo.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    appInfo.pApplicationName = "Mario Party Superstars Vulkan frame test";
    appInfo.apiVersion = VK_API_VERSION_1_0;
    VkInstanceCreateInfo instanceInfo{};
    instanceInfo.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    instanceInfo.pApplicationInfo = &appInfo;
    instanceInfo.enabledExtensionCount = 2;
    instanceInfo.ppEnabledExtensionNames = instanceExtensions;
    VkResult vr = vkCreateInstance(&instanceInfo, nullptr, &instance);
    if (vr != VK_SUCCESS) {
        error = "ERROR: vkCreateInstance failed (" + std::to_string((int)vr) + ").";
        cleanup(); return resultText(error);
    }

    VkAndroidSurfaceCreateInfoKHR androidSurfaceInfo{};
    androidSurfaceInfo.sType = VK_STRUCTURE_TYPE_ANDROID_SURFACE_CREATE_INFO_KHR;
    androidSurfaceInfo.window = window;
    vr = vkCreateAndroidSurfaceKHR(instance, &androidSurfaceInfo, nullptr, &surface);
    if (vr != VK_SUCCESS) {
        error = "ERROR: Android Vulkan surface creation failed (" + std::to_string((int)vr) + ").";
        cleanup(); return resultText(error);
    }

    uint32_t gpuCount = 0;
    vr = vkEnumeratePhysicalDevices(instance, &gpuCount, nullptr);
    if (vr != VK_SUCCESS || gpuCount == 0) {
        error = "ERROR: No Vulkan physical GPU found.";
        cleanup(); return resultText(error);
    }
    std::vector<VkPhysicalDevice> gpus(gpuCount);
    vkEnumeratePhysicalDevices(instance, &gpuCount, gpus.data());

    VkPhysicalDevice physical = VK_NULL_HANDLE;
    uint32_t queueFamily = UINT32_MAX;
    VkPhysicalDeviceProperties gpuProperties{};
    for (VkPhysicalDevice candidate : gpus) {
        uint32_t count = 0;
        vkGetPhysicalDeviceQueueFamilyProperties(candidate, &count, nullptr);
        std::vector<VkQueueFamilyProperties> families(count);
        vkGetPhysicalDeviceQueueFamilyProperties(candidate, &count, families.data());
        for (uint32_t i = 0; i < count; ++i) {
            VkBool32 canPresent = VK_FALSE;
            VkResult support = vkGetPhysicalDeviceSurfaceSupportKHR(candidate, i, surface, &canPresent);
            if (support == VK_SUCCESS && canPresent && (families[i].queueFlags & VK_QUEUE_GRAPHICS_BIT)) {
                physical = candidate;
                queueFamily = i;
                vkGetPhysicalDeviceProperties(candidate, &gpuProperties);
                break;
            }
        }
        if (physical != VK_NULL_HANDLE) break;
    }
    if (physical == VK_NULL_HANDLE) {
        error = "ERROR: No graphics queue supports presentation to this Android surface.";
        cleanup(); return resultText(error);
    }

    float priority = 1.0f;
    VkDeviceQueueCreateInfo queueInfo{};
    queueInfo.sType = VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO;
    queueInfo.queueFamilyIndex = queueFamily;
    queueInfo.queueCount = 1;
    queueInfo.pQueuePriorities = &priority;
    const char* deviceExtensions[] = { VK_KHR_SWAPCHAIN_EXTENSION_NAME };
    VkDeviceCreateInfo deviceInfo{};
    deviceInfo.sType = VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO;
    deviceInfo.queueCreateInfoCount = 1;
    deviceInfo.pQueueCreateInfos = &queueInfo;
    deviceInfo.enabledExtensionCount = 1;
    deviceInfo.ppEnabledExtensionNames = deviceExtensions;
    vr = vkCreateDevice(physical, &deviceInfo, nullptr, &device);
    if (vr != VK_SUCCESS) {
        error = "ERROR: Could not create Vulkan device/swapchain support (" + std::to_string((int)vr) + ").";
        cleanup(); return resultText(error);
    }
    vkGetDeviceQueue(device, queueFamily, 0, &queue);

    VkSurfaceCapabilitiesKHR caps{};
    vr = vkGetPhysicalDeviceSurfaceCapabilitiesKHR(physical, surface, &caps);
    if (vr != VK_SUCCESS) {
        error = "ERROR: Could not query Android surface capabilities.";
        cleanup(); return resultText(error);
    }
    uint32_t formatCount = 0;
    vkGetPhysicalDeviceSurfaceFormatsKHR(physical, surface, &formatCount, nullptr);
    if (formatCount == 0) {
        error = "ERROR: Surface exposes no Vulkan formats.";
        cleanup(); return resultText(error);
    }
    std::vector<VkSurfaceFormatKHR> formats(formatCount);
    vkGetPhysicalDeviceSurfaceFormatsKHR(physical, surface, &formatCount, formats.data());
    VkSurfaceFormatKHR chosen = formats[0];
    for (const auto& f : formats) {
        if (f.format == VK_FORMAT_B8G8R8A8_UNORM &&
            f.colorSpace == VK_COLOR_SPACE_SRGB_NONLINEAR_KHR) { chosen = f; break; }
    }

    VkExtent2D extent = caps.currentExtent;
    if (extent.width == UINT32_MAX) {
        extent.width = static_cast<uint32_t>(ANativeWindow_getWidth(window));
        extent.height = static_cast<uint32_t>(ANativeWindow_getHeight(window));
        extent.width = std::max(caps.minImageExtent.width, std::min(caps.maxImageExtent.width, extent.width));
        extent.height = std::max(caps.minImageExtent.height, std::min(caps.maxImageExtent.height, extent.height));
    }
    if (extent.width == 0 || extent.height == 0) {
        error = "ERROR: Android surface has zero dimensions.";
        cleanup(); return resultText(error);
    }
    uint32_t imageCount = caps.minImageCount + 1;
    if (caps.maxImageCount > 0 && imageCount > caps.maxImageCount) imageCount = caps.maxImageCount;
    VkCompositeAlphaFlagBitsKHR alpha = VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR;
    const VkCompositeAlphaFlagBitsKHR alphaOptions[] = {
        VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR, VK_COMPOSITE_ALPHA_PRE_MULTIPLIED_BIT_KHR,
        VK_COMPOSITE_ALPHA_POST_MULTIPLIED_BIT_KHR, VK_COMPOSITE_ALPHA_INHERIT_BIT_KHR
    };
    for (auto option : alphaOptions) {
        if (caps.supportedCompositeAlpha & option) { alpha = option; break; }
    }
    VkSwapchainCreateInfoKHR swapInfo{};
    swapInfo.sType = VK_STRUCTURE_TYPE_SWAPCHAIN_CREATE_INFO_KHR;
    swapInfo.surface = surface;
    swapInfo.minImageCount = imageCount;
    swapInfo.imageFormat = chosen.format;
    swapInfo.imageColorSpace = chosen.colorSpace;
    swapInfo.imageExtent = extent;
    swapInfo.imageArrayLayers = 1;
    swapInfo.imageUsage = VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT;
    swapInfo.imageSharingMode = VK_SHARING_MODE_EXCLUSIVE;
    swapInfo.preTransform = caps.currentTransform;
    swapInfo.compositeAlpha = alpha;
    swapInfo.presentMode = VK_PRESENT_MODE_FIFO_KHR;
    swapInfo.clipped = VK_TRUE;
    vr = vkCreateSwapchainKHR(device, &swapInfo, nullptr, &swapchain);
    if (vr != VK_SUCCESS) {
        error = "ERROR: vkCreateSwapchainKHR failed (" + std::to_string((int)vr) + ").";
        cleanup(); return resultText(error);
    }

    uint32_t swapImageCount = 0;
    vkGetSwapchainImagesKHR(device, swapchain, &swapImageCount, nullptr);
    std::vector<VkImage> images(swapImageCount);
    vkGetSwapchainImagesKHR(device, swapchain, &swapImageCount, images.data());

    VkAttachmentDescription attachment{};
    attachment.format = chosen.format;
    attachment.samples = VK_SAMPLE_COUNT_1_BIT;
    attachment.loadOp = VK_ATTACHMENT_LOAD_OP_CLEAR;
    attachment.storeOp = VK_ATTACHMENT_STORE_OP_STORE;
    attachment.stencilLoadOp = VK_ATTACHMENT_LOAD_OP_DONT_CARE;
    attachment.stencilStoreOp = VK_ATTACHMENT_STORE_OP_DONT_CARE;
    attachment.initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
    attachment.finalLayout = VK_IMAGE_LAYOUT_PRESENT_SRC_KHR;
    VkAttachmentReference colorRef{0, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL};
    VkSubpassDescription subpass{};
    subpass.pipelineBindPoint = VK_PIPELINE_BIND_POINT_GRAPHICS;
    subpass.colorAttachmentCount = 1;
    subpass.pColorAttachments = &colorRef;
    VkSubpassDependency dependency{};
    dependency.srcSubpass = VK_SUBPASS_EXTERNAL;
    dependency.dstSubpass = 0;
    dependency.srcStageMask = VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;
    dependency.dstStageMask = VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;
    dependency.dstAccessMask = VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT;
    VkRenderPassCreateInfo passInfo{};
    passInfo.sType = VK_STRUCTURE_TYPE_RENDER_PASS_CREATE_INFO;
    passInfo.attachmentCount = 1;
    passInfo.pAttachments = &attachment;
    passInfo.subpassCount = 1;
    passInfo.pSubpasses = &subpass;
    passInfo.dependencyCount = 1;
    passInfo.pDependencies = &dependency;
    vr = vkCreateRenderPass(device, &passInfo, nullptr, &renderPass);
    if (vr != VK_SUCCESS) {
        error = "ERROR: Could not create Vulkan render pass.";
        cleanup(); return resultText(error);
    }

    imageViews.resize(swapImageCount, VK_NULL_HANDLE);
    framebuffers.resize(swapImageCount, VK_NULL_HANDLE);
    for (uint32_t i = 0; i < swapImageCount; ++i) {
        VkImageViewCreateInfo viewInfo{};
        viewInfo.sType = VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO;
        viewInfo.image = images[i];
        viewInfo.viewType = VK_IMAGE_VIEW_TYPE_2D;
        viewInfo.format = chosen.format;
        viewInfo.subresourceRange.aspectMask = VK_IMAGE_ASPECT_COLOR_BIT;
        viewInfo.subresourceRange.baseMipLevel = 0;
        viewInfo.subresourceRange.levelCount = 1;
        viewInfo.subresourceRange.baseArrayLayer = 0;
        viewInfo.subresourceRange.layerCount = 1;
        vr = vkCreateImageView(device, &viewInfo, nullptr, &imageViews[i]);
        if (vr != VK_SUCCESS) {
            error = "ERROR: Could not create swapchain image view.";
            cleanup(); return resultText(error);
        }
        VkFramebufferCreateInfo fbInfo{};
        fbInfo.sType = VK_STRUCTURE_TYPE_FRAMEBUFFER_CREATE_INFO;
        fbInfo.renderPass = renderPass;
        fbInfo.attachmentCount = 1;
        fbInfo.pAttachments = &imageViews[i];
        fbInfo.width = extent.width;
        fbInfo.height = extent.height;
        fbInfo.layers = 1;
        vr = vkCreateFramebuffer(device, &fbInfo, nullptr, &framebuffers[i]);
        if (vr != VK_SUCCESS) {
            error = "ERROR: Could not create swapchain framebuffer.";
            cleanup(); return resultText(error);
        }
    }

    VkCommandPoolCreateInfo poolInfo{};
    poolInfo.sType = VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO;
    poolInfo.flags = VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT;
    poolInfo.queueFamilyIndex = queueFamily;
    vr = vkCreateCommandPool(device, &poolInfo, nullptr, &commandPool);
    if (vr != VK_SUCCESS) {
        error = "ERROR: Could not create Vulkan command pool.";
        cleanup(); return resultText(error);
    }
    commandBuffers.resize(swapImageCount, VK_NULL_HANDLE);
    VkCommandBufferAllocateInfo allocInfo{};
    allocInfo.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO;
    allocInfo.commandPool = commandPool;
    allocInfo.level = VK_COMMAND_BUFFER_LEVEL_PRIMARY;
    allocInfo.commandBufferCount = swapImageCount;
    vr = vkAllocateCommandBuffers(device, &allocInfo, commandBuffers.data());
    if (vr != VK_SUCCESS) {
        error = "ERROR: Could not allocate Vulkan command buffers.";
        cleanup(); return resultText(error);
    }
    for (uint32_t i = 0; i < swapImageCount; ++i) {
        VkCommandBufferBeginInfo begin{};
        begin.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
        vkBeginCommandBuffer(commandBuffers[i], &begin);
        VkClearValue clear{};
        clear.color.float32[0] = 0.035f;
        clear.color.float32[1] = 0.11f;
        clear.color.float32[2] = 0.22f;
        clear.color.float32[3] = 1.0f;
        VkRenderPassBeginInfo renderBegin{};
        renderBegin.sType = VK_STRUCTURE_TYPE_RENDER_PASS_BEGIN_INFO;
        renderBegin.renderPass = renderPass;
        renderBegin.framebuffer = framebuffers[i];
        renderBegin.renderArea.extent = extent;
        renderBegin.clearValueCount = 1;
        renderBegin.pClearValues = &clear;
        vkCmdBeginRenderPass(commandBuffers[i], &renderBegin, VK_SUBPASS_CONTENTS_INLINE);
        vkCmdEndRenderPass(commandBuffers[i]);
        vr = vkEndCommandBuffer(commandBuffers[i]);
        if (vr != VK_SUCCESS) {
            error = "ERROR: Could not record Vulkan clear command.";
            cleanup(); return resultText(error);
        }
    }

    VkSemaphoreCreateInfo semaphoreInfo{};
    semaphoreInfo.sType = VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO;
    if (vkCreateSemaphore(device, &semaphoreInfo, nullptr, &imageAvailable) != VK_SUCCESS ||
        vkCreateSemaphore(device, &semaphoreInfo, nullptr, &renderFinished) != VK_SUCCESS) {
        error = "ERROR: Could not create Vulkan frame semaphores.";
        cleanup(); return resultText(error);
    }

    uint32_t imageIndex = 0;
    vr = vkAcquireNextImageKHR(device, swapchain, UINT64_MAX, imageAvailable, VK_NULL_HANDLE, &imageIndex);
    if (vr != VK_SUCCESS && vr != VK_SUBOPTIMAL_KHR) {
        error = "ERROR: Could not acquire swapchain image (" + std::to_string((int)vr) + ").";
        cleanup(); return resultText(error);
    }
    VkPipelineStageFlags waitStage = VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;
    VkSubmitInfo submit{};
    submit.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
    submit.waitSemaphoreCount = 1;
    submit.pWaitSemaphores = &imageAvailable;
    submit.pWaitDstStageMask = &waitStage;
    submit.commandBufferCount = 1;
    submit.pCommandBuffers = &commandBuffers[imageIndex];
    submit.signalSemaphoreCount = 1;
    submit.pSignalSemaphores = &renderFinished;
    vr = vkQueueSubmit(queue, 1, &submit, VK_NULL_HANDLE);
    if (vr != VK_SUCCESS) {
        error = "ERROR: Vulkan queue submission failed.";
        cleanup(); return resultText(error);
    }
    VkPresentInfoKHR present{};
    present.sType = VK_STRUCTURE_TYPE_PRESENT_INFO_KHR;
    present.waitSemaphoreCount = 1;
    present.pWaitSemaphores = &renderFinished;
    present.swapchainCount = 1;
    present.pSwapchains = &swapchain;
    present.pImageIndices = &imageIndex;
    vr = vkQueuePresentKHR(queue, &present);
    vkQueueWaitIdle(queue);

    std::ostringstream report;
    report << "SUCCESS: Vulkan swapchain created and test frame submitted.";
    report << "\\nGPU: " << gpuProperties.deviceName;
    report << "\\nFrame: " << extent.width << " x " << extent.height;
    report << "\\nSwapchain images: " << swapImageCount;
    report << "\\nPresentation result: " << (vr == VK_SUCCESS || vr == VK_SUBOPTIMAL_KHR ? "OK" : "VkResult " + std::to_string((int)vr));
    report << "\\nThis is a clear-color test only; no Switch game code is running.";
    cleanup();
    return resultText(report.str());
}


// Stage 11: stable runtime ABI contract probe. This is intentionally a
// capability/status stub until a complete, license-compatible emulator core
// is integrated. It does not load arbitrary shared libraries or execute ROMs.
extern "C"
JNIEXPORT jstring JNICALL
Java_com_lixmodz_supermarioparty_MainActivity_nativeRuntimeStatusLegacy(
        JNIEnv* env, jobject /* this */) {
    return env->NewStringUTF(
        "Runtime ABI contract: v1 (interface groundwork compiled)."
        "\nCore backend: NOT LINKED."
        "\nGame launch: UNAVAILABLE."
        "\nNext integration gate: audited ARM64 emulator core + Android JNI lifecycle + renderer bridge."
    );
}
