#!/usr/bin/env python3
"""
AboutLibraries JSON generator and verification tool for Bazel projects.
Supports two modes:
1. Pin mode (default): Fetches Maven POMs concurrently over HTTP and generates res/raw/aboutlibraries.json.
2. Verify mode (--verify): Runs offline inside Bazel sandbox to assert aboutlibraries.json matches android_install.json.
"""

import argparse
import concurrent.futures
import json
import os
import sys
import urllib.request
import xml.etree.ElementTree as ET


def parse_artifact_string(artifact_str):
    coord = artifact_str.split("@")[0]
    parts = coord.split(":")
    if len(parts) < 3:
        return None
    return {
        "groupId": parts[0],
        "artifactId": parts[1],
        "version": parts[-1],
    }


def download_pom(group_id, artifact_id, version, repos):
    group_path = group_id.replace(".", "/")

    for repo in repos:
        clean_repo = repo.rstrip("/")
        url = f"{clean_repo}/{group_path}/{artifact_id}/{version}/{artifact_id}-{version}.pom"
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 (X11; Linux x86_64)"})
            with urllib.request.urlopen(req, timeout=10) as response:
                return response.read()
        except Exception:
            continue
    return None


def extract_licenses_and_parent(pom_bytes, current_version):
    try:
        root = ET.fromstring(pom_bytes)
        licenses = []
        parent_info = None

        for elem in list(root):
            tag = elem.tag.split("}")[-1]
            if tag == "licenses":
                for license_elem in elem:
                    if license_elem.tag.split("}")[-1] != "license":
                        continue
                    lic_name = None
                    lic_url = None
                    for child in license_elem:
                        child_tag = child.tag.split("}")[-1]
                        if child_tag == "name":
                            lic_name = child.text
                        elif child_tag == "url":
                            lic_url = child.text
                    if lic_name:
                        licenses.append({
                            "name": lic_name.strip(),
                            "url": lic_url.strip() if lic_url else ""
                        })
            elif tag == "parent":
                p_group, p_artifact, p_version = None, None, None
                for child in elem:
                    child_tag = child.tag.split("}")[-1]
                    if child_tag == "groupId":
                        p_group = child.text
                    elif child_tag == "artifactId":
                        p_artifact = child.text
                    elif child_tag == "version":
                        p_version = child.text
                if p_group and p_artifact:
                    if not p_version or p_version.startswith("${"):
                        p_version = current_version
                    parent_info = {
                        "groupId": p_group.strip(),
                        "artifactId": p_artifact.strip(),
                        "version": p_version.strip()
                    }

        return licenses, parent_info
    except Exception:
        return [], None


def _clean_text(text):
    if not text or "${" in text:
        return ""
    return " ".join(text.split())


def _child_text(elem, wanted_tag):
    for child in elem:
        if child.tag.split("}")[-1] == wanted_tag:
            return _clean_text(child.text)
    return ""


def extract_leaf_metadata(pom_bytes):
    metadata = {
        "name": "",
        "description": "",
        "website": "",
        "developers": [],
        "organization": None,
        "scm": None,
    }
    try:
        root = ET.fromstring(pom_bytes)
    except Exception:
        return metadata

    for elem in list(root):
        tag = elem.tag.split("}")[-1]
        if tag == "name":
            metadata["name"] = _clean_text(elem.text)
        elif tag == "description":
            metadata["description"] = _clean_text(elem.text)
        elif tag == "url":
            metadata["website"] = _clean_text(elem.text)
        elif tag == "developers":
            for developer in elem:
                if developer.tag.split("}")[-1] != "developer":
                    continue
                dev_name = _child_text(developer, "name")
                if not dev_name:
                    continue
                entry = {"name": dev_name}
                dev_url = _child_text(developer, "organizationUrl")
                if dev_url:
                    entry["organisationUrl"] = dev_url
                metadata["developers"].append(entry)
        elif tag == "organization":
            org_name = _child_text(elem, "name")
            if org_name:
                org_url = _child_text(elem, "url")
                metadata["organization"] = (
                    {"name": org_name, "url": org_url} if org_url else {"name": org_name}
                )
        elif tag == "scm":
            scm_url = _child_text(elem, "url")
            if scm_url:
                metadata["scm"] = {"url": scm_url}

    return metadata


def resolve_artifact_licenses(group_id, artifact_id, version, repos, visited=None):
    if visited is None:
        visited = set()

    key = f"{group_id}:{artifact_id}:{version}"
    if key in visited:
        return []
    visited.add(key)

    pom_bytes = download_pom(group_id, artifact_id, version, repos)
    if not pom_bytes:
        return []

    licenses, parent = extract_licenses_and_parent(pom_bytes, version)
    if licenses:
        return licenses

    if parent:
        parent_licenses = resolve_artifact_licenses(
            parent["groupId"], parent["artifactId"], parent["version"], repos, visited
        )
        if parent_licenses:
            return parent_licenses

    return []


def process_artifact(item, repos):
    coord_info = parse_artifact_string(item[0])
    if not coord_info:
        return None

    group_id = coord_info["groupId"]
    artifact_id = coord_info["artifactId"]
    version = coord_info["version"]

    unique_id = f"{group_id}:{artifact_id}"

    pom_bytes = download_pom(group_id, artifact_id, version, repos)
    metadata = extract_leaf_metadata(pom_bytes) if pom_bytes else extract_leaf_metadata(b"")

    pom_licenses = []
    if pom_bytes:
        pom_licenses, parent = extract_licenses_and_parent(pom_bytes, version)
        if not pom_licenses and parent:
            pom_licenses = resolve_artifact_licenses(
                parent["groupId"],
                parent["artifactId"],
                parent["version"],
                repos,
                visited={f"{group_id}:{artifact_id}:{version}"},
            )
    if not pom_licenses:
        raise RuntimeError(f"Could not resolve licenses for {unique_id}:{version} (even via parent POM chain).")

    library = {
        "uniqueId": unique_id,
        "artifactId": artifact_id,
        "groupId": group_id,
        "artifactVersion": version,
        "name": metadata["name"] or artifact_id,
        "description": metadata["description"],
        "website": metadata["website"],
        "developers": metadata["developers"],
    }
    if metadata["organization"] is not None:
        library["organization"] = metadata["organization"]
    if metadata["scm"] is not None:
        library["scm"] = metadata["scm"]
    library["licenses"] = pom_licenses
    library["funding"] = []
    return library


def parse_reachable_coordinates(reachable_query_xml_path):
    """Extract groupId:artifactId allow-list from `bazel query --output=xml` output.

    Coordinates appear both as a rule attribute
    (<string name="maven_coordinates" value="g:a:v"/>) and inside tags
    (<string value="maven_coordinates=g:a:v"/>); aar_import rules only
    carry the tag form, so both must be read.
    """
    coordinates = set()
    try:
        root = ET.parse(reachable_query_xml_path).getroot()
    except ET.ParseError as e:
        raise RuntimeError(
            f"Invalid reachable-query XML {reachable_query_xml_path}: {e}"
        ) from e
    for elem in root.iter():
        if elem.tag.split("}")[-1] != "string":
            continue
        value = elem.get("value") or ""
        if elem.get("name") == "maven_coordinates":
            coord_value = value
        elif value.startswith("maven_coordinates="):
            coord_value = value.split("=", 1)[1]
        else:
            continue
        parts = coord_value.split("@")[0].split(":")
        if len(parts) >= 3:
            coordinates.add(f"{parts[0]}:{parts[1]}")
    return coordinates


def run_pin_mode(lockfile_path, output_json_path, reachable_query_xml_path=None):
    print(f"Reading lockfile: {lockfile_path}")
    with open(lockfile_path, "r", encoding="utf-8") as f:
        lock_data = json.load(f)

    repos = list(lock_data.get("repositories", {}).keys())
    default_repos = [
        "https://repo1.maven.org/maven2",
        "https://maven-central.storage-download.googleapis.com/maven2",
        "https://dl.google.com/dl/android/maven2",
    ]
    repos = list(dict.fromkeys(repos + [r for r in default_repos if r not in repos]))

    artifacts = lock_data.get("artifacts", [])
    libraries = []
    licenses_map = {}
    seen = set()

    reachable = None
    if reachable_query_xml_path:
        reachable = parse_reachable_coordinates(reachable_query_xml_path)
        if not reachable:
            raise RuntimeError(
                f"No maven_coordinates found in reachable-query XML: {reachable_query_xml_path}"
            )

    unique_artifacts = []
    for item in artifacts:
        if not item or not isinstance(item, list) or len(item) == 0:
            continue
        coord_info = parse_artifact_string(item[0])
        if not coord_info:
            continue
        unique_id = f"{coord_info['groupId']}:{coord_info['artifactId']}"
        if reachable is not None and unique_id not in reachable:
            continue
        if unique_id in seen:
            continue
        seen.add(unique_id)
        unique_artifacts.append(item)

    if reachable is not None and not unique_artifacts:
        raise RuntimeError(
            f"No lockfile artifacts match reachable-query XML: {reachable_query_xml_path}"
        )

    print(f"Resolving licenses for {len(unique_artifacts)} dependencies over HTTP...")
    with concurrent.futures.ThreadPoolExecutor(max_workers=16) as executor:
        future_to_art = {
            executor.submit(process_artifact, item, repos): item
            for item in unique_artifacts
        }
        for future in concurrent.futures.as_completed(future_to_art):
            lib_data = future.result()
            if not lib_data:
                continue

            license_keys = []
            for lic in lib_data["licenses"]:
                lic_name = lic["name"]
                lic_url = lic["url"]
                lic_key = "".join(c if c.isalnum() else "_" for c in lic_name.lower())
                existing = licenses_map.get(lic_key)
                if existing is None or (lic_name, lic_url) < (existing["name"], existing["url"]):
                    licenses_map[lic_key] = {"name": lic_name, "url": lic_url}
                license_keys.append(lic_key)

            lib_data["licenses"] = license_keys
            libraries.append(lib_data)

    libraries.sort(key=lambda x: x["uniqueId"])
    result = {
        "libraries": libraries,
        "licenses": dict(sorted(licenses_map.items())),
    }

    os.makedirs(os.path.dirname(output_json_path), exist_ok=True)
    with open(output_json_path, "w", encoding="utf-8") as f:
        json.dump(result, f, indent=2)

    print(f"Successfully generated AboutLibraries metadata at: {output_json_path}")


def _dead_verify_all_lockfile_artifacts(existing_libs, existing_licenses, artifacts):
    # Dead code, kept intentionally: the former lockfile->JSON completeness
    # check. It is superseded by the JSON->lockfile checks in
    # run_verify_mode because aboutlibraries.json now contains only
    # artifacts reachable from the app binary, so requiring every
    # lockfile artifact would always fail.
    errors = []
    for item in artifacts:
        if not item or not isinstance(item, list) or len(item) == 0:
            continue
        coord_info = parse_artifact_string(item[0])
        if not coord_info:
            continue

        group_id = coord_info["groupId"]
        artifact_id = coord_info["artifactId"]
        version = coord_info["version"]
        unique_id = f"{group_id}:{artifact_id}"

        if unique_id not in existing_libs:
            errors.append(f"Missing artifact in aboutlibraries.json: {unique_id}:{version}")
            continue

        existing_item = existing_libs[unique_id]
        existing_version = existing_item.get("artifactVersion")
        if existing_version != version:
            errors.append(f"Mismatched version for {unique_id}: expected {version}, found {existing_version}")

        lib_licenses = existing_item.get("licenses", [])
        if not lib_licenses:
            errors.append(f"No licenses assigned for {unique_id}")
        else:
            for l_key in lib_licenses:
                if l_key not in existing_licenses:
                    errors.append(f"Invalid license key '{l_key}' referenced by {unique_id}")
    return errors


def run_verify_mode(lockfile_path, input_json_path, stamp_path):
    if not os.path.exists(lockfile_path):
        print(f"ERROR: Lockfile not found: {lockfile_path}", file=sys.stderr)
        sys.exit(1)
    if not os.path.exists(input_json_path):
        print(f"ERROR: aboutlibraries.json not found: {input_json_path}", file=sys.stderr)
        print("Please run: bazel run //:repin", file=sys.stderr)
        sys.exit(1)

    with open(lockfile_path, "r", encoding="utf-8") as f:
        lock_data = json.load(f)

    with open(input_json_path, "r", encoding="utf-8") as f:
        about_data = json.load(f)

    existing_libs = {
        lib.get("uniqueId"): lib
        for lib in about_data.get("libraries", [])
    }
    existing_licenses = about_data.get("licenses", {})

    artifacts = lock_data.get("artifacts", [])
    errors = []

    lock_versions = {}
    for item in artifacts:
        if not item or not isinstance(item, list) or len(item) == 0:
            continue
        coord_info = parse_artifact_string(item[0])
        if not coord_info:
            continue
        lock_versions.setdefault(
            f"{coord_info['groupId']}:{coord_info['artifactId']}", coord_info["version"]
        )

    libraries_list = about_data.get("libraries", [])
    if not libraries_list:
        errors.append("aboutlibraries.json contains no libraries")

    seen_library_ids = set()
    for lib in libraries_list:
        unique_id = lib.get("uniqueId")
        if not unique_id:
            errors.append("Library entry without uniqueId in aboutlibraries.json")
            continue
        if unique_id in seen_library_ids:
            errors.append(f"Duplicate library entry in aboutlibraries.json: {unique_id}")
            continue
        seen_library_ids.add(unique_id)

        if unique_id not in lock_versions:
            errors.append(f"Library in aboutlibraries.json not found in lockfile: {unique_id}")
            continue
        if lib.get("artifactVersion") != lock_versions[unique_id]:
            errors.append(
                f"Mismatched version for {unique_id}: expected {lock_versions[unique_id]}, "
                f"found {lib.get('artifactVersion')}"
            )

        lib_licenses = lib.get("licenses", [])
        if not lib_licenses:
            errors.append(f"No licenses assigned for {unique_id}")
        else:
            for l_key in lib_licenses:
                license_entry = existing_licenses.get(l_key)
                if license_entry is None:
                    errors.append(f"Invalid license key '{l_key}' referenced by {unique_id}")
                elif not license_entry.get("name"):
                    errors.append(f"Invalid license entry '{l_key}' referenced by {unique_id}")

    if errors:
        print("ERROR: AboutLibraries verification failed!", file=sys.stderr)
        for err in errors:
            print(f"  - {err}", file=sys.stderr)
        print("\nTo resolve this issue, please run:\n  bazel run //:repin\n", file=sys.stderr)
        sys.exit(1)

    if stamp_path:
        os.makedirs(os.path.dirname(stamp_path), exist_ok=True) if os.path.dirname(stamp_path) else None
        with open(stamp_path, "w", encoding="utf-8") as f:
            f.write("OK\n")

    print("AboutLibraries verification passed successfully.")


def main():
    parser = argparse.ArgumentParser(description="AboutLibraries generator and verification tool")
    parser.add_argument("--verify", action="store_true", help="Run in offline verification mode")
    parser.add_argument("--lockfile", help="Path to lockfile (default: android_install.json)")
    parser.add_argument("--input", help="Path to input aboutlibraries.json (required in verify mode)")
    parser.add_argument("--output", help="Path to output aboutlibraries.json (default: res/raw/aboutlibraries.json)")
    parser.add_argument("--stamp", help="Path to output stamp file (verify mode)")
    parser.add_argument("--reachable-query-xml", help="Path to bazel query --output=xml listing artifacts reachable from the app binary (pin mode)")
    args = parser.parse_args()

    workspace_dir = os.environ.get("BUILD_WORKSPACE_DIRECTORY", os.getcwd())

    def resolve_path(p, default_rel):
        if not p:
            return os.path.join(workspace_dir, default_rel)
        if os.path.isabs(p) or os.path.exists(p):
            return p
        return os.path.join(workspace_dir, p)

    lockfile_path = resolve_path(args.lockfile, "android_install.json")

    if args.verify:
        if not args.input:
            print("ERROR: --input is required in --verify mode", file=sys.stderr)
            sys.exit(1)
        input_json_path = resolve_path(args.input, "")
        run_verify_mode(lockfile_path, input_json_path, args.stamp)
    else:
        output_json_path = resolve_path(args.output, "res/raw/aboutlibraries.json")
        reachable_query_xml = (
            resolve_path(args.reachable_query_xml, args.reachable_query_xml)
            if args.reachable_query_xml
            else None
        )
        try:
            run_pin_mode(lockfile_path, output_json_path, reachable_query_xml)
        except RuntimeError as e:
            print(f"ERROR: {e}", file=sys.stderr)
            sys.exit(1)


if __name__ == "__main__":
    main()
