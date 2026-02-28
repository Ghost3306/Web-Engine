# import subprocess


# URLS = [
#     "https://youtu.be/rkW_0_ZDDw0",
#     "https://youtu.be/TmXL3Ejl9II",
#     "https://youtu.be/OK8Vu12zN8A",
#     "https://youtu.be/MVeeRCRw5kM",
   
# ]
# #url = "https://youtu.be/dR9B_gPxjkk?si=Tr5bCiUP1I9YBPIl"
# subprocess.run([
#     "gradlew.bat",
#     "run",
#     f"--args={url}"
# ], shell=True)


import subprocess
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

# ================= CONFIG =================

URLS = [
    "https://youtu.be/-YlmnPh-6rE?si=w4OXmFMmm5z8Wt3N",
    "https://youtu.be/GX9x62kFsVU?si=P65PJsGIUJL0dXkA",
    "https://youtu.be/lBvbNxiVmZA?si=W_LKB92iK2LQFMSW",
    "https://youtu.be/6d5SS0gS5bU?si=XtJ45ZN35YyZBUu-",
]

MAX_WORKERS = 3

# Absolute path to Gradle project
PROJECT_DIR = Path(r"D:\newpipe-downloader")
GRADLEW = PROJECT_DIR / "gradlew.bat"

if not GRADLEW.exists():
    raise FileNotFoundError(f"gradlew.bat not found at {GRADLEW}")

# =========================================


def run_download(url, index):
    print(f"\nStarting job {index}: {url}")

    process = subprocess.Popen(
        [
            str(GRADLEW),
            "run",
            f"--args={url}"
        ],
        cwd=PROJECT_DIR,                  
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        text=True
    )

    for line in process.stdout:
        print(f"[job {index}] {line}", end="")

    process.wait()

    if process.returncode != 0:
        raise RuntimeError(f"Download failed for job {index}")

    return f"Job {index} completed"


def main():
    with ThreadPoolExecutor(max_workers=MAX_WORKERS) as executor:
        futures = [
            executor.submit(run_download, url, i + 1)
            for i, url in enumerate(URLS)
        ]

        for future in as_completed(futures):
            try:
                print(future.result())
            except Exception as e:
                print(e)


if __name__ == "__main__":
    main()
