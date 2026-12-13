import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const capacitorDir = path.join(__dirname, '..', 'node_modules', '@capacitor');

if (fs.existsSync(capacitorDir)) {
    // Look at all subfolders in @capacitor
    const plugins = fs.readdirSync(capacitorDir);
    
    plugins.forEach(plugin => {
        // Core android folder structure vs Plugin android folder structure
        const possiblePaths = [
            path.join(capacitorDir, plugin, 'android', 'capacitor', 'build.gradle'), // Core
            path.join(capacitorDir, plugin, 'android', 'build.gradle') // Plugins like camera
        ];

        possiblePaths.forEach(targetFile => {
            if (fs.existsSync(targetFile)) {
                let content = fs.readFileSync(targetFile, 'utf8');
                if (content.includes('proguard-android.txt')) {
                    content = content.replace(
                        /getDefaultProguardFile\('proguard-android\.txt'\)/g, 
                        "getDefaultProguardFile('proguard-android-optimize.txt')"
                    );
                    fs.writeFileSync(targetFile, content, 'utf8');
                    console.log(`✅ Patched @capacitor/${plugin} to support modern AGP`);
                }
            }
        });
    });
} else {
    console.warn('⚠️ Could not find @capacitor directory to patch.');
}
