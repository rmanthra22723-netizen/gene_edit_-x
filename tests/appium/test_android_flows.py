"""300 emulator-driven Supabase configuration validation cases, with no network calls."""

from __future__ import annotations

import os
from pathlib import Path

import pytest
from appium import webdriver
from appium.options.android import UiAutomator2Options
from appium.webdriver.common.appiumby import AppiumBy
from selenium.webdriver.support.ui import WebDriverWait


ROOT = Path(__file__).resolve().parents[2]
APP_PATH = Path(os.environ.get(
    "HELIX_ANDROID_APK",
    ROOT / "backend" / "android" / "app" / "build" / "outputs" / "apk" / "debug" / "app-debug.apk",
))
APP_ID = "com.helix.genomics"


def build_cases() -> list[dict[str, str]]:
    invalid_urls = [
        {"id": f"TC-ANDROID-URL-{index:03d}", "url": f"not-a-url-{index:03d}"}
        for index in range(150)
    ]
    missing_keys = [
        {"id": f"TC-ANDROID-KEY-{index:03d}", "url": f"http://localhost:{10000 + index}"}
        for index in range(150)
    ]
    return invalid_urls + missing_keys


ANDROID_CASES = build_cases()


@pytest.fixture(scope="session")
def device():
    if not APP_PATH.is_file():
        raise FileNotFoundError(f"Expected Android debug APK at {APP_PATH}")

    options = UiAutomator2Options()
    options.platform_name = "Android"
    options.automation_name = "UiAutomator2"
    options.device_name = os.environ.get("ANDROID_DEVICE_NAME", "emulator-5554")
    options.app = str(APP_PATH.resolve())
    options.app_package = APP_ID
    options.app_activity = ".ui.splash.SplashActivity"
    options.full_reset = True
    options.no_reset = False
    options.set_capability("appium:newCommandTimeout", 600)
    options.set_capability("appium:uiautomator2ServerInstallTimeout", 120000)
    options.set_capability("appium:uiautomator2ServerLaunchTimeout", 120000)
    driver = webdriver.Remote(
        os.environ.get("APPIUM_SERVER_URL", "http://127.0.0.1:4723"),
        options=options,
    )
    driver.implicitly_wait(0)
    try:
        WebDriverWait(driver, 90).until(
            lambda current: current.find_elements(AppiumBy.ID, f"{APP_ID}:id/btnDemoFill")
        )
        yield driver
    finally:
        driver.quit()


@pytest.mark.parametrize("case", ANDROID_CASES, ids=lambda case: case["id"])
def test_supabase_config_rejects_bad_url_or_missing_key(device, case):
    wait = WebDriverWait(device, 10)
    device.find_element(AppiumBy.ID, f"{APP_ID}:id/btnDemoFill").click()
    url_input = wait.until(
        lambda current: current.find_element(AppiumBy.ID, f"{APP_ID}:id/etSupabaseUrl")
    )
    key_input = wait.until(
        lambda current: current.find_element(AppiumBy.ID, f"{APP_ID}:id/etSupabaseKey")
    )
    url_input.clear()
    url_input.send_keys(case["url"])
    key_input.clear()
    device.hide_keyboard()
    device.find_element(AppiumBy.ID, f"{APP_ID}:id/btnTestAndSave").click()

    expected_message = (
        "valid Supabase URL"
        if case["id"].startswith("TC-ANDROID-URL-")
        else "anon or publishable key"
    )
    alert = wait.until(
        lambda current: (
            element
            if (element := current.find_element(AppiumBy.ID, f"{APP_ID}:id/tvConfigAlert")).is_displayed()
            and expected_message in element.text
            else False
        )
    )
    assert expected_message in alert.text

    # URL inputs are deliberately invalid or have no key, so the app must not call a host.
    device.back()
    wait.until(lambda current: current.find_elements(AppiumBy.ID, f"{APP_ID}:id/btnDemoFill"))