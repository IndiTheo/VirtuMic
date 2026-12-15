_MAX_PRERELEASE_ORDINAL = 98
_STABLE_SLOT = 99

def compute_version_code(version_str, prerelease_ordinal):
    """Computes the module versionCode.

    The code is strictly increasing along the release order: every release of
    a version line owns a slot, pre-releases come first and the stable release
    closes the line with the highest slot.
    """
    raw = version_str.lstrip("v")
    pieces = raw.split("-", 1)
    base = pieces[0]
    prerelease = pieces[1] if len(pieces) > 1 else ""

    parts = base.split(".")
    if len(parts) != 3:
        fail("version '%s' must be X.Y.Z[-label.N]" % version_str)
    major = int(parts[0])
    minor = int(parts[1])
    patch = int(parts[2])

    if prerelease:
        if prerelease_ordinal == "":
            fail("pre-release version '%s' requires --define PRERELEASE_ORDINAL=<n>" % version_str)
        ordinal = int(prerelease_ordinal)
        if ordinal < 0 or ordinal > _MAX_PRERELEASE_ORDINAL:
            fail("pre-release ordinal %d of version '%s' must be between 0 and %d"
                 % (ordinal, version_str, _MAX_PRERELEASE_ORDINAL))
        slot = ordinal
    else:
        slot = _STABLE_SLOT

    return (major * 1000000) + (minor * 1000) + (patch * 100) + slot

def _module_prop_impl(ctx):
    version_code = compute_version_code(ctx.attr.version, ctx.var.get("PRERELEASE_ORDINAL", ""))
    formatted_version = ctx.attr.version if ctx.attr.version.startswith("v") else "v" + ctx.attr.version

    update_url = ctx.var.get("UPDATE_JSON_URL", "")
    update_json_line = "updateJson=" + update_url if update_url else ""

    ctx.actions.expand_template(
        template = ctx.file.template,
        output = ctx.outputs.out,
        substitutions = {
            "{VERSION}": formatted_version,
            "{VERSION_CODE}": str(version_code),
            "{UPDATE_JSON_LINE}": update_json_line,
        },
    )

module_prop = rule(
    implementation = _module_prop_impl,
    attrs = {
        "template": attr.label(mandatory = True, allow_single_file = True),
        "version": attr.string(default = "0.1.0"),
        "out": attr.output(mandatory = True),
    },
)

def _version_code_impl(ctx):
    version_code = compute_version_code(ctx.attr.version, ctx.var.get("PRERELEASE_ORDINAL", ""))
    ctx.actions.write(output = ctx.outputs.out, content = str(version_code))

version_code_file = rule(
    implementation = _version_code_impl,
    attrs = {
        "version": attr.string(default = "0.1.0"),
        "out": attr.output(mandatory = True),
    },
)
