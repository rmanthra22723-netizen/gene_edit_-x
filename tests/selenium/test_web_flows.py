"""300 browser-driven registration validation cases against the local web UI."""

from __future__ import annotations

import socket
import subprocess
import sys
import time
import urllib.request
from pathlib import Path

import pytest
from selenium import webdriver
from selenium.webdriver.chrome.options import Options
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait


ROOT = Path(__file__).resolve().parents[2]
WEB_DIR = ROOT / "web"


def build_cases() -> list[dict[str, str]]:
    cases = [
        {"id": f"TC-WEB-NAME-{index:03d}", "kind": "name", "value": chr(0x410 + index)}
        for index in range(100)
    ]
    cases.extend(
        {"id": f"TC-WEB-PASSWORD-{index:03d}", "kind": "password", "value": f"Aa{index:03d}"}
        for index in range(100)
    )
    cases.extend(
        {"id": f"TC-WEB-MISMATCH-{index:03d}", "kind": "mismatch", "value": f"Different{index:03d}!"}
        for index in range(100)
    )
    return cases


WEB_CASES = build_cases()


@pytest.fixture(scope="session")
def browser():
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        port = sock.getsockname()[1]

    server = subprocess.Popen(
        [sys.executable, "-m", "http.server", str(port), "--bind", "127.0.0.1", "--directory", str(WEB_DIR)],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    )
    base_url = f"http://127.0.0.1:{port}"
    for _ in range(100):
        try:
            urllib.request.urlopen(base_url, timeout=1).close()
            break
        except OSError:
            if server.poll() is not None:
                raise RuntimeError("The local web test server stopped unexpectedly.")
            time.sleep(0.1)
    else:
        server.terminate()
        raise RuntimeError("The local web test server did not start.")

    options = Options()
    options.add_argument("--headless=new")
    options.add_argument("--no-sandbox")
    options.add_argument("--disable-dev-shm-usage")
    options.add_argument("--window-size=1440,1000")
    driver = webdriver.Chrome(options=options)
    driver.set_page_load_timeout(20)
    driver.get(base_url)
    WebDriverWait(driver, 10).until(
        EC.visibility_of_element_located((By.ID, "authShell"))
    )
    driver.find_element(By.CSS_SELECTOR, '[data-auth-switch="register"]').click()
    WebDriverWait(driver, 3).until(
        EC.visibility_of_element_located((By.ID, "registerForm"))
    )
    try:
        yield driver
    finally:
        driver.quit()
        server.terminate()
        server.wait(timeout=5)


@pytest.mark.parametrize("case", WEB_CASES, ids=lambda case: case["id"])
def test_registration_rejects_invalid_input(browser, case):
    if case["kind"] == "name":
        name = case["value"]
        password = confirm = "Secure123!"
        expected = "Please enter your full name."
    elif case["kind"] == "password":
        name = "Valid Name"
        password = confirm = case["value"]
        expected = "Password must be at least 8 characters long."
    else:
        name = "Valid Name"
        password = "Secure123!"
        confirm = case["value"]
        expected = "Passwords do not match."

    browser.execute_script(
        """
        document.querySelector('#registerName').value = arguments[0];
        document.querySelector('#registerPassword').value = arguments[1];
        document.querySelector('#registerConfirm').value = arguments[2];
        document.querySelector('#registerForm').requestSubmit();
        """,
        name,
        password,
        confirm,
    )
    assert WebDriverWait(browser, 3).until(
        EC.text_to_be_present_in_element((By.ID, "authAlert"), expected)
    )
    assert browser.find_element(By.ID, "registerForm").is_displayed()