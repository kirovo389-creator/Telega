#!/usr/bin/env python3
"""Reject an upstream clone or malformed Firebase client before a stable build."""
import json
import re
import sys
from pathlib import Path


def validate(config):
    project = config["project_info"]
    if not project.get("project_id") or project.get("project_id") == "tmessages2":
        raise ValueError("use a Firebase project under the Telega maintainer's control")
    project_number = project.get("project_number")
    if not isinstance(project_number, str) or not re.fullmatch(r"[0-9]+", project_number):
        raise ValueError("missing Firebase project number")
    clients = [c for c in config["client"]
               if c["client_info"]["android_client_info"]["package_name"] == "org.telega.messenger"]
    if len(clients) != 1:
        raise ValueError("expected exactly one registered org.telega.messenger Android client")
    client = clients[0]
    app_id = client["client_info"].get("mobilesdk_app_id", "")
    if not re.fullmatch(rf"1:{project_number}:android:[0-9a-fA-F]+", app_id):
        raise ValueError("Firebase Android app ID does not match the project")
    if sum(c["client_info"].get("mobilesdk_app_id") == app_id for c in config["client"]) != 1:
        raise ValueError("Firebase Android app ID is reused by another package")
    if not any(item.get("current_key") for item in client.get("api_key", [])):
        raise ValueError("stable Firebase Android client has no API key")


if __name__ == "__main__":
    try:
        validate(json.loads(Path(sys.argv[1]).read_text(encoding="utf-8")))
    except (OSError, ValueError, KeyError, TypeError, IndexError) as error:
        # Never print config values or parser input.
        message = str(error) if type(error) is ValueError else "unreadable or malformed Firebase configuration"
        sys.exit("Invalid Telega Firebase config: " + message)
