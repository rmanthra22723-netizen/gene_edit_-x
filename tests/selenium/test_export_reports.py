"""Generate downloadable sample analysis reports for the GitHub Actions artifact."""

from __future__ import annotations

import os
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
SAMPLE_SEQUENCE = "GCTACTCCTGTGGAGAACTCTGTGGAGGCTAAGGCTAAC"


@pytest.fixture
def report_browser(tmp_path):
    report_dir = Path(os.environ.get("HELIX_REPORT_OUTPUT_DIR", tmp_path / "analysis-exports"))
    report_dir.mkdir(parents=True, exist_ok=True)

    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        port = sock.getsockname()[1]

    server = subprocess.Popen(
        [
            sys.executable,
            "-m",
            "http.server",
            str(port),
            "--bind",
            "127.0.0.1",
            "--directory",
            str(ROOT),
        ],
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
                raise RuntimeError("The local report test server stopped unexpectedly.")
            time.sleep(0.1)
    else:
        server.terminate()
        raise RuntimeError("The local report test server did not start.")

    options = Options()
    options.add_argument("--headless=new")
    options.add_argument("--no-sandbox")
    options.add_argument("--disable-dev-shm-usage")
    options.add_argument("--window-size=1440,1000")
    options.add_experimental_option(
        "prefs",
        {
            "download.default_directory": str(report_dir.resolve()),
            "download.prompt_for_download": False,
            "download.directory_upgrade": True,
            "safebrowsing.enabled": True,
        },
    )
    driver = None
    try:
        driver = webdriver.Chrome(options=options)
        driver.set_page_load_timeout(20)
        driver.get(base_url)
        WebDriverWait(driver, 10).until(
            lambda page: "ready" in page.find_element(By.CSS_SELECTOR, ".app-shell").get_attribute("class").split()
        )
        yield driver, report_dir
    finally:
        if driver is not None:
            driver.quit()
        server.terminate()
        server.wait(timeout=5)


def wait_for_download(report_dir: Path, filename: str) -> Path:
    report = report_dir / filename
    deadline = time.monotonic() + 15
    while time.monotonic() < deadline:
        if report.is_file() and not list(report_dir.glob("*.crdownload")):
            return report
        time.sleep(0.1)
    raise AssertionError(f"Browser did not download {filename}.")


def test_download_excel_and_html_analysis_reports(report_browser):
    browser, report_dir = report_browser
    wait = WebDriverWait(browser, 10)

    wait.until(EC.element_to_be_clickable((By.CSS_SELECTOR, '[data-view="analysis"]'))).click()
    sequence_input = wait.until(EC.visibility_of_element_located((By.ID, "sequenceInput")))
    sequence_input.send_keys(SAMPLE_SEQUENCE)
    browser.find_element(By.ID, "analyzeButton").click()
    wait.until(EC.element_to_be_clickable((By.ID, "excelResultButton")))

    browser.find_element(By.ID, "excelResultButton").click()
    excel_report = wait_for_download(report_dir, "helix-genomic-report.xls")
    browser.find_element(By.ID, "htmlResultButton").click()
    html_report = wait_for_download(report_dir, "helix-genomic-report.html")

    for report in (excel_report, html_report):
        content = report.read_text(encoding="utf-8")
        assert "Sickle cell" in content
        assert "HBB" in content
        assert SAMPLE_SEQUENCE in content
