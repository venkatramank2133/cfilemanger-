#include <jni.h>
#include <string>
#include <vector>
#include <algorithm>
#include <dirent.h>

extern "C" JNIEXPORT jstring JNICALL
Java_com_cfilemanager_MainActivity_listFiles(
        JNIEnv* env, jobject, jstring path) {
    const char* p = env->GetStringUTFChars(path, nullptr);
    std::vector<std::string> folders;
    std::vector<std::string> files;

    DIR* dir = opendir(p);
    if (dir) {
        struct dirent* e;
        while ((e = readdir(dir)) != nullptr) {
            std::string name = e->d_name;
            if (name == "." || name == "..") continue;
            if (e->d_type == DT_DIR) folders.push_back(name);
            else files.push_back(name);
        }
        closedir(dir);
    }
    env->ReleaseStringUTFChars(path, p);

    std::sort(folders.begin(), folders.end());
    std::sort(files.begin(), files.end());

    std::string out;
    for (auto& f : folders) out += "📁 " + f + "\n";
    for (auto& f : files) out += "📄 " + f + "\n";
    if (out.empty()) out = "Empty folder";
    return env->NewStringUTF(out.c_str());
}
