import copy
import importlib.util
import unittest
from pathlib import Path


spec = importlib.util.spec_from_file_location(
    "telega_firebase", Path(__file__).resolve().parents[1] / "validate-telega-firebase.py")
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)

BASE = {
    "project_info": {"project_id": "telega-fixture", "project_number": "12345"},
    "client": [{
        "client_info": {
            "android_client_info": {"package_name": "org.telega.messenger"},
            "mobilesdk_app_id": "1:12345:android:abc42",
        },
        "api_key": [{"current_key": "test-not-a-real-key"}],
    }],
}


class FirebaseConfigTests(unittest.TestCase):
    def setUp(self):
        self.config = copy.deepcopy(BASE)

    def test_valid_config(self):
        module.validate(self.config)

    def test_reject_upstream_project(self):
        self.config["project_info"]["project_id"] = "tmessages2"
        with self.assertRaises(ValueError):
            module.validate(self.config)

    def test_reject_beta_only(self):
        self.config["client"][0]["client_info"]["android_client_info"]["package_name"] += ".beta"
        with self.assertRaises(ValueError):
            module.validate(self.config)

    def test_reject_mismatched_sender_project(self):
        self.config["project_info"]["project_number"] = "99999"
        with self.assertRaises(ValueError):
            module.validate(self.config)

    def test_reject_duplicate_app_id(self):
        beta = copy.deepcopy(self.config["client"][0])
        beta["client_info"]["android_client_info"]["package_name"] += ".beta"
        self.config["client"].append(beta)
        with self.assertRaises(ValueError):
            module.validate(self.config)

    def test_reject_missing_api_key(self):
        self.config["client"][0]["api_key"] = []
        with self.assertRaises(ValueError):
            module.validate(self.config)


if __name__ == "__main__":
    unittest.main()
