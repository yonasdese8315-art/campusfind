# Campus Images Directory

## 📸 Required Images

Place the following BDU Polytechnic Campus images in this directory:

### **1. aerial-view.jpg** (HERO BACKGROUND)
- **Used in:** Hero section background
- **Recommended size:** 1920x1080px or higher
- **Description:** Aerial/panoramic view of BDU campus showing buildings and landscape
- **Purpose:** Main hero background image with text overlay

### **2. bdu-gate.jpg**
- **Used in:** Features/About sections
- **Recommended size:** 800x600px
- **Description:** Main entrance gate of BDU Polytechnic Campus

### **3. admin-building.jpg**
- **Used in:** About section
- **Recommended size:** 800x600px
- **Description:** Administrative building of BDU campus

### **4. campus-grounds.jpg**
- **Used in:** Features section
- **Recommended size:** 800x600px
- **Description:** Campus grounds, walkways, or outdoor spaces

### **5. academic-building.jpg**
- **Used in:** About section detail image
- **Recommended size:** 400x300px
- **Description:** Academic buildings with yellow/characteristic BDU architecture

## 🎨 Image Guidelines

### **Format:**
- Preferred: **JPG** (best for photographs)
- Alternative: PNG (larger file size)
- Avoid: BMP, TIFF (too large)

### **Size Recommendations:**
- **Hero background:** 1920x1080px (Full HD) - up to 2560x1440px (2K)
- **Feature images:** 800x600px
- **Detail images:** 400x300px
- Keep file sizes under 500KB each for good performance

### **Quality:**
- High resolution (at least 72 DPI for web)
- Good lighting and clear visibility
- Avoid blurry or dark images
- Landscape orientation preferred

### **Content:**
- Show BDU branding and architecture
- Include recognizable campus landmarks
- Professional-looking photos
- No people close-ups (privacy)

## 📂 Current Status

```
frontend/public/campus/
├── README.md ✅ (this file)
├── aerial-view.jpg ⏳ (NEEDED - Main hero background)
├── bdu-gate.jpg ⏳ (NEEDED)
├── admin-building.jpg ⏳ (NEEDED)
├── campus-grounds.jpg ⏳ (NEEDED)
└── academic-building.jpg ⏳ (NEEDED)
```

## 🚀 How to Add Images

### **Option 1: From Google Maps (as mentioned)**
1. Find "Bahir Dar University Polytechnic Campus" on Google Maps
2. Look for good quality photos in the gallery
3. Take screenshots or save images
4. Rename appropriately and place in this folder

### **Option 2: From Your Own Photos**
1. Take professional photos of BDU campus
2. Edit/crop to recommended sizes
3. Save as JPG format
4. Name according to the list above
5. Copy to this directory

### **Option 3: Placeholder Until Real Images**
If you don't have images yet, you can use placeholder services:
- https://picsum.photos/1920/1080 (random images)
- Or create solid color backgrounds temporarily

## 🔧 After Adding Images

1. **Verify file names match exactly:**
   - `aerial-view.jpg` (lowercase, with hyphen)
   - `bdu-gate.jpg`
   - `admin-building.jpg`
   - `campus-grounds.jpg`
   - `academic-building.jpg`

2. **Check file sizes:**
   ```powershell
   Get-ChildItem -Path "C:\Users\H\campusfind\frontend\public\campus" -File | Select-Object Name, @{Name="SizeKB";Expression={[math]::Round($_.Length/1KB,2)}}
   ```

3. **Refresh your browser** (Ctrl + F5) to clear cache

4. **Verify images load** in the homepage

## 🎨 Where Images Are Used

### **HomePage.vue:**
```html
<!-- Hero Background -->
<section class="hero">
  <!-- Background: /campus/aerial-view.jpg -->
</section>

<!-- About Section -->
<div class="about-image">
  <img src="/campus/admin-building.jpg" />
  <img class="about-image__detail" src="/campus/academic-building.jpg" />
</div>
```

## 🐛 Troubleshooting

**Image not showing?**
- ✓ Check file name exactly matches (case-sensitive on some systems)
- ✓ File is in correct folder: `frontend/public/campus/`
- ✓ File extension is `.jpg` not `.jpeg` or `.JPG`
- ✓ Clear browser cache (Ctrl + F5)
- ✓ Check browser console for 404 errors

**Image too large (slow loading)?**
- Compress images using:
  - https://tinypng.com/ (online)
  - Image editing software (Photoshop, GIMP)
  - Windows Photos app (resize option)

**Image quality poor?**
- Use higher resolution source images
- Avoid excessive compression
- Ensure good lighting in original photo

## 📝 Notes

- Images in `public/` folder are served directly at runtime
- No import needed in Vue components
- Use path: `/campus/image-name.jpg` (starting with `/`)
- Images are referenced in CSS and HTML templates

---

**Status:** Waiting for campus images to be added
**Priority:** High (needed for homepage hero section)
**Next Step:** Add the 5 campus images listed above
