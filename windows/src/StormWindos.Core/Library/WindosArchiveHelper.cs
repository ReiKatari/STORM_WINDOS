// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Diagnostics;
using System.Formats.Tar;
using System.IO.Compression;
using System.Security.Cryptography;
using System.Text;
using StormWindos.Core.Native;
using StormWindos.Core.Paths;

namespace StormWindos.Core.Library;

/// <summary>
/// Full cross-format archive & compressed image engine for STORM WINDOS (Windows x64):
/// supports .zip, .dosz, .exo, .7z, .rar, .tar, .tar.gz/.tgz, .tar.bz2/.tbz2, .tar.xz/.txz, .gz, .bz2, .xz.
/// Multi-file DOS/Windows archives are repacked cleanly into .zip preserving subdirectories;
/// MSX/Zemmix/SpectraVideo archives extract the primary playable cartridge/disk/tape image.
/// </summary>
public static class WindosArchiveHelper
{
    private const long MaxExtractBytes = 2L * 1024 * 1024 * 1024;

    private static readonly HashSet<string> s_msxExtensions = new(StringComparer.OrdinalIgnoreCase)
    {
        ".rom", ".mx1", ".mx2", ".dsk", ".cas", ".ri", ".tsx", ".m3u"
    };

    private static readonly HashSet<string> s_dosSelfContainedImages = new(StringComparer.OrdinalIgnoreCase)
    {
        ".zip", ".dosz", ".iso", ".chd", ".img", ".ima", ".flp", ".vhd", ".vhdx", ".vmdk", ".vdi", ".hdd"
    };

    public static bool IsMsxPlatform(WindosPlatform platform) =>
        platform is WindosPlatform.Msx or WindosPlatform.Msx2 or WindosPlatform.Msx2Plus
            or WindosPlatform.MsxTurboR or WindosPlatform.DaewooZemmix
            or WindosPlatform.SpectraVideoSv318 or WindosPlatform.SpectraVideoSv328;

    public static bool IsZipMagic(string filePath) => HasMagic(filePath, [0x50, 0x4B, 0x03, 0x04]) || HasMagic(filePath, [0x50, 0x4B, 0x05, 0x06]);
    public static bool IsSevenZMagic(string filePath) => HasMagic(filePath, [0x37, 0x7A, 0xBC, 0xAF, 0x27, 0x1C]);
    public static bool IsRarMagic(string filePath) => HasMagic(filePath, [0x52, 0x61, 0x72, 0x21, 0x1A, 0x07]);
    public static bool IsGzipMagic(string filePath) => HasMagic(filePath, [0x1F, 0x8B]);
    public static bool IsBzip2Magic(string filePath) => HasMagic(filePath, [0x42, 0x5A, 0x68]);
    public static bool IsXzMagic(string filePath) => HasMagic(filePath, [0xFD, 0x37, 0x7A, 0x58, 0x5A, 0x00]);

    public static bool IsExternalContainerOrCompressed(string path)
    {
        string low = path.ToLowerInvariant();
        if (low.EndsWith(".tar.gz", StringComparison.Ordinal) ||
            low.EndsWith(".tar.bz2", StringComparison.Ordinal) ||
            low.EndsWith(".tar.xz", StringComparison.Ordinal))
        {
            return true;
        }
        string ext = Path.GetExtension(low);
        if (ext is ".7z" or ".rar" or ".exo" or ".tar" or ".tgz" or ".tbz2" or ".txz" or ".gz" or ".bz2" or ".xz")
        {
            return true;
        }
        return IsSevenZMagic(path) || IsRarMagic(path) || IsGzipMagic(path) || IsBzip2Magic(path) || IsXzMagic(path);
    }

    public static bool PrepareSgwArchivePayload(
        string archivePath,
        string baseFileName,
        WindosPlatform platform,
        string targetDir,
        string workCacheDir,
        string stagedOutputPath,
        out string finalFileName)
    {
        finalFileName = SanitizeLeaf(baseFileName);
        bool isMsx = IsMsxPlatform(platform);
        bool keepZipIntact = !isMsx;

        if (IsZipMagic(archivePath) && keepZipIntact)
        {
            string ext = Path.GetExtension(finalFileName).ToLowerInvariant();
            if (ext is not (".zip" or ".dosz"))
            {
                finalFileName = Path.GetFileNameWithoutExtension(finalFileName) + ".zip";
            }
            File.Move(archivePath, stagedOutputPath, overwrite: true);
            return true;
        }

        // Single compressed image (.gz / .bz2 / .xz, non-tar)
        string lowName = baseFileName.ToLowerInvariant();
        if ((IsGzipMagic(archivePath) && !lowName.EndsWith(".tar.gz", StringComparison.Ordinal) && !lowName.EndsWith(".tgz", StringComparison.Ordinal)) &&
            TryDecompressGzipSingle(archivePath, baseFileName, stagedOutputPath, out string gzInnerName))
        {
            if (IsZipMagic(stagedOutputPath) || IsTarFile(stagedOutputPath))
            {
                string nestedCopy = stagedOutputPath + ".tar";
                File.Move(stagedOutputPath, nestedCopy, overwrite: true);
                bool nestedOk = PrepareSgwArchivePayload(nestedCopy, gzInnerName, platform, targetDir, workCacheDir, stagedOutputPath, out finalFileName);
                try { File.Delete(nestedCopy); } catch { }
                return nestedOk;
            }
            finalFileName = SanitizeLeaf(gzInnerName);
            return true;
        }

        string tempExtractDir = Path.Combine(workCacheDir, $"ext_{Guid.NewGuid():N}");
        Directory.CreateDirectory(tempExtractDir);
        try
        {
            bool extractedOk = false;
            if (IsZipMagic(archivePath))
            {
                extractedOk = ExtractZipSafe(archivePath, tempExtractDir);
            }
            else if (lowName.EndsWith(".tar", StringComparison.Ordinal) || IsTarFile(archivePath))
            {
                extractedOk = ExtractTarStreamSafe(File.OpenRead(archivePath), tempExtractDir);
            }
            else if (lowName.EndsWith(".tar.gz", StringComparison.Ordinal) || lowName.EndsWith(".tgz", StringComparison.Ordinal))
            {
                using var fs = File.OpenRead(archivePath);
                using var gz = new GZipStream(fs, CompressionMode.Decompress);
                extractedOk = ExtractTarStreamSafe(gz, tempExtractDir);
            }
            else
            {
                extractedOk = ExtractWithExternalToolsPreservingTree(archivePath, tempExtractDir);
            }

            if (!extractedOk)
            {
                return false;
            }

            var files = Directory.EnumerateFiles(tempExtractDir, "*.*", SearchOption.AllDirectories)
                .Where(f => new FileInfo(f).Length > 0)
                .ToList();
            if (files.Count == 0) return false;

            if (isMsx)
            {
                string? chosen = files.FirstOrDefault(f => s_msxExtensions.Contains(Path.GetExtension(f)));
                if (string.IsNullOrWhiteSpace(chosen)) return false;
                finalFileName = SanitizeLeaf(Path.GetFileName(chosen));
                File.Copy(chosen, stagedOutputPath, overwrite: true);
                return true;
            }

            if (files.Count == 1)
            {
                string ext = Path.GetExtension(files[0]).ToLowerInvariant();
                if (s_dosSelfContainedImages.Contains(ext))
                {
                    finalFileName = SanitizeLeaf(Path.GetFileName(files[0]));
                    File.Copy(files[0], stagedOutputPath, overwrite: true);
                    return true;
                }
            }

            // Multi-file DOS/Windows tree (.7z / .rar / .tar.* / .exo): repack preserving full directory hierarchy into .zip
            string stem = StripArchiveSuffixes(baseFileName);
            if (string.IsNullOrWhiteSpace(stem)) stem = "game";
            finalFileName = SanitizeLeaf(stem) + ".zip";
            RepackDirectoryToZip(tempExtractDir, stagedOutputPath);
            return File.Exists(stagedOutputPath) && new FileInfo(stagedOutputPath).Length > 0;
        }
        finally
        {
            try { if (Directory.Exists(tempExtractDir)) Directory.Delete(tempExtractDir, recursive: true); } catch { }
        }
    }

    public static string PreparePlayablePath(string romPath, WindosPlatform platform)
    {
        if (string.IsNullOrWhiteSpace(romPath) || !File.Exists(romPath)) return romPath;
        bool isMsx = IsMsxPlatform(platform);
        bool needsStaging = IsExternalContainerOrCompressed(romPath) || (isMsx && IsZipMagic(romPath));
        if (!needsStaging) return romPath;

        try
        {
            var fi = new FileInfo(romPath);
            string cacheKey = Sha1Hex($"{fi.FullName}|{fi.Length}|{fi.LastWriteTimeUtc.Ticks}|{platform}");
            string stageDir = Path.Combine(StormWindosPaths.CacheDirectory, "playable_stage");
            Directory.CreateDirectory(stageDir);
            string markerPath = Path.Combine(stageDir, cacheKey + ".path");
            if (File.Exists(markerPath))
            {
                string cached = File.ReadAllText(markerPath).Trim();
                if (!string.IsNullOrWhiteSpace(cached) && File.Exists(cached) && new FileInfo(cached).Length > 0)
                {
                    return cached;
                }
            }

            string tmpOut = Path.Combine(stageDir, cacheKey + ".tmp");
            if (PrepareSgwArchivePayload(
                    archivePath: romPath,
                    baseFileName: Path.GetFileName(romPath),
                    platform: platform,
                    targetDir: stageDir,
                    workCacheDir: stageDir,
                    stagedOutputPath: tmpOut,
                    out string outName))
            {
                string ext = Path.GetExtension(outName);
                if (string.IsNullOrWhiteSpace(ext)) ext = isMsx ? ".rom" : ".zip";
                string finalPlayable = Path.Combine(stageDir, cacheKey + ext);
                File.Move(tmpOut, finalPlayable, overwrite: true);
                File.WriteAllText(markerPath, finalPlayable);
                return finalPlayable;
            }
            if (File.Exists(tmpOut)) File.Delete(tmpOut);
        }
        catch
        {
        }
        return romPath;
    }

    private static bool TryDecompressGzipSingle(string srcPath, string origName, string dstPath, out string innerName)
    {
        string trimmed = origName.EndsWith(".gz", StringComparison.OrdinalIgnoreCase)
            ? origName[..^3]
            : origName;
        innerName = Path.GetFileName(trimmed);
        if (string.IsNullOrWhiteSpace(innerName)) innerName = "disk.img";

        try
        {
            using var raw = File.OpenRead(srcPath);
            using var gz = new GZipStream(raw, CompressionMode.Decompress);
            using var outFs = new FileStream(dstPath, FileMode.Create, FileAccess.Write, FileShare.None, 81920);
            gz.CopyTo(outFs, 81920);
            outFs.Flush();
            return new FileInfo(dstPath).Length > 0;
        }
        catch
        {
            return false;
        }
    }

    private static bool ExtractZipSafe(string zipPath, string outDir)
    {
        string fullRoot = Path.GetFullPath(outDir).TrimEnd(Path.DirectorySeparatorChar, Path.AltDirectorySeparatorChar) + Path.DirectorySeparatorChar;
        long total = 0;
        using var archive = ZipFile.OpenRead(zipPath);
        foreach (var entry in archive.Entries)
        {
            if (string.IsNullOrEmpty(entry.Name)) continue;
            string cleanRel = entry.FullName.Replace('\\', '/').TrimStart('/');
            if (cleanRel.Contains("..", StringComparison.Ordinal)) continue;
            string dest = Path.GetFullPath(Path.Combine(outDir, cleanRel));
            if (!dest.StartsWith(fullRoot, StringComparison.OrdinalIgnoreCase)) continue;
            Directory.CreateDirectory(Path.GetDirectoryName(dest)!);
            total += entry.Length;
            if (total > MaxExtractBytes) return false;
            entry.ExtractToFile(dest, overwrite: true);
        }
        return true;
    }

    private static bool ExtractTarStreamSafe(Stream stream, string outDir)
    {
        string fullRoot = Path.GetFullPath(outDir).TrimEnd(Path.DirectorySeparatorChar, Path.AltDirectorySeparatorChar) + Path.DirectorySeparatorChar;
        long total = 0;
        using (stream)
        using (var reader = new TarReader(stream))
        {
            TarEntry? entry;
            while ((entry = reader.GetNextEntry()) != null)
            {
                if (entry.EntryType is not (TarEntryType.RegularFile or TarEntryType.V7RegularFile)) continue;
                string cleanRel = (entry.Name ?? string.Empty).Replace('\\', '/').TrimStart('/');
                if (string.IsNullOrWhiteSpace(cleanRel) || cleanRel.Contains("..", StringComparison.Ordinal)) continue;
                string dest = Path.GetFullPath(Path.Combine(outDir, cleanRel));
                if (!dest.StartsWith(fullRoot, StringComparison.OrdinalIgnoreCase)) continue;
                Directory.CreateDirectory(Path.GetDirectoryName(dest)!);
                total += Math.Max(0, entry.Length);
                if (total > MaxExtractBytes) return false;
                if (entry.DataStream != null)
                {
                    using var outFs = new FileStream(dest, FileMode.Create, FileAccess.Write, FileShare.None, 81920);
                    entry.DataStream.CopyTo(outFs, 81920);
                    outFs.Flush();
                }
            }
        }
        return true;
    }

    private static bool ExtractWithExternalToolsPreservingTree(string archivePath, string outDir)
    {
        string[] candidates =
        [
            Path.Combine(AppContext.BaseDirectory, "7z.exe"),
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "7-Zip", "7z.exe"),
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86), "7-Zip", "7z.exe"),
            "7z",
            "tar",
        ];

        foreach (string tool in candidates)
        {
            if (Path.IsPathRooted(tool) && !File.Exists(tool)) continue;
            bool isTar = Path.GetFileNameWithoutExtension(tool).Equals("tar", StringComparison.OrdinalIgnoreCase);
            try
            {
                var psi = new ProcessStartInfo
                {
                    FileName = tool,
                    UseShellExecute = false,
                    CreateNoWindow = true,
                    RedirectStandardOutput = true,
                    RedirectStandardError = true,
                };
                if (isTar)
                {
                    psi.ArgumentList.Add("-xf");
                    psi.ArgumentList.Add(archivePath);
                    psi.ArgumentList.Add("-C");
                    psi.ArgumentList.Add(outDir);
                }
                else
                {
                    // 'x' preserves subdirectory layout (unlike 'e' which flattens paths)
                    psi.ArgumentList.Add("x");
                    psi.ArgumentList.Add("-y");
                    psi.ArgumentList.Add($"-o{outDir}");
                    psi.ArgumentList.Add(archivePath);
                }

                using var proc = Process.Start(psi);
                if (proc == null) continue;
                proc.WaitForExit(60000);
                if (proc.ExitCode == 0 && Directory.EnumerateFiles(outDir, "*.*", SearchOption.AllDirectories).Any())
                {
                    return true;
                }
            }
            catch
            {
            }
        }
        return false;
    }

    private static void RepackDirectoryToZip(string sourceDir, string outZipPath)
    {
        using var zip = ZipFile.Open(outZipPath, ZipArchiveMode.Create);
        string fullRoot = Path.GetFullPath(sourceDir).TrimEnd(Path.DirectorySeparatorChar, Path.AltDirectorySeparatorChar) + Path.DirectorySeparatorChar;
        foreach (string file in Directory.EnumerateFiles(sourceDir, "*.*", SearchOption.AllDirectories))
        {
            string full = Path.GetFullPath(file);
            if (!full.StartsWith(fullRoot, StringComparison.OrdinalIgnoreCase)) continue;
            string rel = full[fullRoot.Length..].Replace('\\', '/');
            zip.CreateEntryFromFile(full, rel, CompressionLevel.Optimal);
        }
    }

    private static string StripArchiveSuffixes(string name)
    {
        string low = name.ToLowerInvariant();
        foreach (string suf in new[] { ".tar.gz", ".tar.bz2", ".tar.xz", ".tgz", ".tbz2", ".txz", ".7z", ".rar", ".tar", ".exo", ".gz", ".bz2", ".xz", ".zip", ".dosz" })
        {
            if (low.EndsWith(suf, StringComparison.Ordinal))
            {
                return name[..^suf.Length];
            }
        }
        return Path.GetFileNameWithoutExtension(name);
    }

    private static string SanitizeLeaf(string raw)
    {
        var invalid = Path.GetInvalidFileNameChars();
        var sb = new StringBuilder(raw.Length);
        foreach (char ch in raw)
        {
            sb.Append(Array.IndexOf(invalid, ch) >= 0 ? '_' : ch);
        }
        string clean = sb.ToString().Trim();
        return string.IsNullOrWhiteSpace(clean) ? "game.zip" : clean;
    }

    private static bool IsTarFile(string filePath)
    {
        try
        {
            using var fs = File.OpenRead(filePath);
            if (fs.Length < 265) return false;
            fs.Seek(257, SeekOrigin.Begin);
            byte[] tag = new byte[5];
            return fs.Read(tag, 0, 5) == 5 && Encoding.ASCII.GetString(tag) == "ustar";
        }
        catch
        {
            return false;
        }
    }

    private static bool HasMagic(string filePath, byte[] magic)
    {
        try
        {
            using var fs = File.OpenRead(filePath);
            if (fs.Length < magic.Length) return false;
            byte[] buf = new byte[magic.Length];
            if (fs.Read(buf, 0, magic.Length) != magic.Length) return false;
            for (int i = 0; i < magic.Length; i++)
            {
                if (buf[i] != magic[i]) return false;
            }
            return true;
        }
        catch
        {
            return false;
        }
    }

    private static string Sha1Hex(string text)
    {
        byte[] hash = SHA1.HashData(Encoding.UTF8.GetBytes(text));
        return Convert.ToHexString(hash).ToLowerInvariant();
    }
}
