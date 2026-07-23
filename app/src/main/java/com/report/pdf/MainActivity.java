package com.report.pdf;

import android.Manifest;
import android.animation.*;
import android.app.*;
import android.content.*;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.net.*;
import android.os.*;
import android.text.*;
import android.text.style.*;
import android.util.*;
import android.view.*;
import android.view.View;
import android.view.View.*;
import android.view.animation.*;
import android.webkit.*;
import android.widget.*;
import androidx.annotation.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.report.pdf.databinding.*;
import com.yalantis.ucrop.*;
import java.io.*;
import java.text.*;
import java.util.*;
import java.util.regex.*;
import org.json.*;

public class MainActivity extends AppCompatActivity {
	
	public final int REQ_CD_FP = 101;
	
	private MainBinding binding;
	
	private Intent fp = new Intent(Intent.ACTION_GET_CONTENT);
	
	@Override
	protected void onCreate(Bundle _savedInstanceState) {
		super.onCreate(_savedInstanceState);
		binding = MainBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		initialize(_savedInstanceState);
		
		if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_DENIED) {
			ActivityCompat.requestPermissions(this, new String[] {Manifest.permission.READ_EXTERNAL_STORAGE}, 1000);
		} else {
			initializeLogic();
		}
	}
	
	@Override
	public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
		super.onRequestPermissionsResult(requestCode, permissions, grantResults);
		if (requestCode == 1000) {
			initializeLogic();
		}
	}
	
	private void initialize(Bundle _savedInstanceState) {
		fp.setType("image/*");
		fp.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
		
		binding.button1.setOnLongClickListener(new View.OnLongClickListener() {
			@Override
			public boolean onLongClick(View _view) {
				
				return true;
			}
		});
		
		binding.button1.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View _view) {
				startActivityForResult(fp, REQ_CD_FP);
				binding.button1.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View _view) {
						
						Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
						intent.setType("image/*");
						intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, false);
						
						startActivityForResult(intent, REQ_CD_FP);
						
					}
				});
			}
		});
		
		binding.buttonShare.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View _view) {
				final android.widget.EditText edittext1 = findViewById(R.id.edittext1);
				final android.widget.ImageView imageview1 = findViewById(R.id.imageview1);
				
				String cropData = (edittext1.getTag() != null) ? edittext1.getTag().toString() : "";
				String pdfFileName = edittext1.getText().toString().trim();
				
				if (pdfFileName.isEmpty()) {
					pdfFileName = "Report_" + System.currentTimeMillis();
				}
				
				if (!pdfFileName.endsWith(".pdf")) {
					pdfFileName = pdfFileName + ".pdf";
				}
				
				try {
					android.graphics.Bitmap finalBitmap = null;
					
					// 1. Process Crop Data & Get Clean Bitmap
					if (cropData.contains(",")) {
						String[] coords = cropData.split(",");
						float cLeft = Float.parseFloat(coords[0]);
						float cTop = Float.parseFloat(coords[1]);
						float cRight = Float.parseFloat(coords[2]);
						float cBottom = Float.parseFloat(coords[3]);
						
						String originalPath = "";
						if (coords.length > 4) {
							originalPath = coords[4];
						}
						
						android.graphics.Bitmap fullBitmap = null;
						if (!originalPath.isEmpty() && new java.io.File(originalPath).exists()) {
							fullBitmap = android.graphics.BitmapFactory.decodeFile(originalPath);
						} else {
							android.graphics.drawable.Drawable drawable = imageview1.getDrawable();
							if (drawable instanceof android.graphics.drawable.BitmapDrawable) {
								fullBitmap = ((android.graphics.drawable.BitmapDrawable) drawable).getBitmap();
							}
						}
						
						if (fullBitmap != null && imageview1.getWidth() > 0 && imageview1.getHeight() > 0) {
							float scaleX = (float) fullBitmap.getWidth() / imageview1.getWidth();
							float scaleY = (float) fullBitmap.getHeight() / imageview1.getHeight();
							
							int cropX = (int) (cLeft * scaleX);
							int cropY = (int) (cTop * scaleY);
							int cropW = (int) ((cRight - cLeft) * scaleX);
							int cropH = (int) ((cBottom - cTop) * scaleY);
							
							cropX = Math.max(0, cropX);
							cropY = Math.max(0, cropY);
							if (cropX + cropW > fullBitmap.getWidth()) cropW = fullBitmap.getWidth() - cropX;
							if (cropY + cropH > fullBitmap.getHeight()) cropH = fullBitmap.getHeight() - cropY;
							
							if (cropW > 0 && cropH > 0) {
								finalBitmap = android.graphics.Bitmap.createBitmap(fullBitmap, cropX, cropY, cropW, cropH);
							}
						}
					} else if (!cropData.isEmpty() && new java.io.File(cropData).exists()) {
						finalBitmap = android.graphics.BitmapFactory.decodeFile(cropData);
					}
					
					if (finalBitmap == null) {
						SketchwareUtil.showMessage(getApplicationContext(), "Pehle Image select karein!");
						return;
					}
					
					// 2. Generate Borderless PDF in Cache Directory
					android.graphics.pdf.PdfDocument pdfDocument = new android.graphics.pdf.PdfDocument();
					int imgW = finalBitmap.getWidth();
					int imgH = finalBitmap.getHeight();
					
					android.graphics.pdf.PdfDocument.PageInfo pageInfo = new android.graphics.pdf.PdfDocument.PageInfo.Builder(imgW, imgH, 1).create();
					android.graphics.pdf.PdfDocument.Page page = pdfDocument.startPage(pageInfo);
					
					android.graphics.Canvas canvas = page.getCanvas();
					canvas.drawBitmap(finalBitmap, 0, 0, null);
					pdfDocument.finishPage(page);
					
					java.io.File cacheDir = new java.io.File(getCacheDir(), "pdf_shares");
					if (!cacheDir.exists()) cacheDir.mkdirs();
					
					java.io.File pdfFile = new java.io.File(cacheDir, pdfFileName);
					java.io.FileOutputStream fos = new java.io.FileOutputStream(pdfFile);
					pdfDocument.writeTo(fos);
					pdfDocument.close();
					fos.close();
					
					// 3. Secure Uri via FileProvider
					android.net.Uri pdfUri = androidx.core.content.FileProvider.getUriForFile(
					getApplicationContext(),
					getPackageName() + ".fileprovider",
					pdfFile
					);
					
					// 4. WhatsApp Intent Execution
					android.content.Intent shareIntent = new android.content.Intent(android.content.Intent.ACTION_SEND);
					shareIntent.setType("application/pdf");
					shareIntent.putExtra(android.content.Intent.EXTRA_STREAM, pdfUri);
					shareIntent.putExtra(android.content.Intent.EXTRA_SUBJECT, pdfFileName);
					shareIntent.setPackage("com.whatsapp");
					shareIntent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
					
					try {
						startActivity(shareIntent);
					} catch (android.content.ActivityNotFoundException e) {
						android.content.Intent chooser = android.content.Intent.createChooser(shareIntent, "Share PDF using");
						chooser.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
						startActivity(chooser);
					}
					
				} catch (Exception e) {
					SketchwareUtil.showMessage(getApplicationContext(), "Share Error: " + e.getMessage());
				}
				
			}
		});
		
		binding.button2.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View _view) {
				final android.widget.EditText edittext1 = findViewById(R.id.edittext1);
				final android.widget.ImageView imageview1 = findViewById(R.id.imageview1);
				
				String cropData = (edittext1.getTag() != null) ? edittext1.getTag().toString() : "";
				String pdfFileName = edittext1.getText().toString().trim();
				
				if (pdfFileName.isEmpty()) {
					pdfFileName = "Report_" + System.currentTimeMillis();
				}
				
				if (!pdfFileName.endsWith(".pdf")) {
					pdfFileName = pdfFileName + ".pdf";
				}
				
				try {
					android.graphics.Bitmap finalBitmap = null;
					
					// 1. WhatsApp Crop Data Processing (Clean Original Bitmap)
					if (cropData.contains(",")) {
						String[] coords = cropData.split(",");
						float cLeft = Float.parseFloat(coords[0]);
						float cTop = Float.parseFloat(coords[1]);
						float cRight = Float.parseFloat(coords[2]);
						float cBottom = Float.parseFloat(coords[3]);
						
						String originalPath = "";
						if (coords.length > 4) {
							originalPath = coords[4];
						}
						
						android.graphics.Bitmap fullBitmap = null;
						if (!originalPath.isEmpty() && new java.io.File(originalPath).exists()) {
							fullBitmap = android.graphics.BitmapFactory.decodeFile(originalPath);
						} else {
							android.graphics.drawable.Drawable drawable = imageview1.getDrawable();
							if (drawable instanceof android.graphics.drawable.BitmapDrawable) {
								fullBitmap = ((android.graphics.drawable.BitmapDrawable) drawable).getBitmap();
							}
						}
						
						if (fullBitmap != null && imageview1.getWidth() > 0 && imageview1.getHeight() > 0) {
							float scaleX = (float) fullBitmap.getWidth() / imageview1.getWidth();
							float scaleY = (float) fullBitmap.getHeight() / imageview1.getHeight();
							
							int cropX = (int) (cLeft * scaleX);
							int cropY = (int) (cTop * scaleY);
							int cropW = (int) ((cRight - cLeft) * scaleX);
							int cropH = (int) ((cBottom - cTop) * scaleY);
							
							cropX = Math.max(0, cropX);
							cropY = Math.max(0, cropY);
							if (cropX + cropW > fullBitmap.getWidth()) cropW = fullBitmap.getWidth() - cropX;
							if (cropY + cropH > fullBitmap.getHeight()) cropH = fullBitmap.getHeight() - cropY;
							
							if (cropW > 0 && cropH > 0) {
								finalBitmap = android.graphics.Bitmap.createBitmap(fullBitmap, cropX, cropY, cropW, cropH);
							}
						}
					} else if (!cropData.isEmpty() && new java.io.File(cropData).exists()) {
						finalBitmap = android.graphics.BitmapFactory.decodeFile(cropData);
					}
					
					if (finalBitmap == null) {
						SketchwareUtil.showMessage(getApplicationContext(), "Pehle Image select karein!");
						return;
					}
					
					// 2. Dynamic PDF Page (Zero White Margin / Borderless)
					android.graphics.pdf.PdfDocument pdfDocument = new android.graphics.pdf.PdfDocument();
					
					int imgW = finalBitmap.getWidth();
					int imgH = finalBitmap.getHeight();
					
					android.graphics.pdf.PdfDocument.PageInfo pageInfo = new android.graphics.pdf.PdfDocument.PageInfo.Builder(imgW, imgH, 1).create();
					android.graphics.pdf.PdfDocument.Page page = pdfDocument.startPage(pageInfo);
					
					android.graphics.Canvas canvas = page.getCanvas();
					canvas.drawBitmap(finalBitmap, 0, 0, null); // Edge to Edge Draw
					pdfDocument.finishPage(page);
					
					// 3. Save PDF File
					if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
						android.content.ContentValues values = new android.content.ContentValues();
						values.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, pdfFileName);
						values.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
						values.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOCUMENTS);
						
						android.net.Uri uri = getContentResolver().insert(android.provider.MediaStore.Files.getContentUri("external"), values);
						
						if (uri != null) {
							java.io.OutputStream os = getContentResolver().openOutputStream(uri);
							pdfDocument.writeTo(os);
							if (os != null) os.close();
							pdfDocument.close();
							SketchwareUtil.showMessage(getApplicationContext(), "PDF Saved without borders!");
						}
					} else {
						java.io.File dir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOCUMENTS);
						if (!dir.exists()) dir.mkdirs();
						
						java.io.File pdfFile = new java.io.File(dir, pdfFileName);
						java.io.FileOutputStream fos = new java.io.FileOutputStream(pdfFile);
						pdfDocument.writeTo(fos);
						pdfDocument.close();
						fos.close();
						
						SketchwareUtil.showMessage(getApplicationContext(), "PDF Saved: " + pdfFile.getAbsolutePath());
					}
					
				} catch (Exception e) {
					SketchwareUtil.showMessage(getApplicationContext(), "PDF Error: " + e.getMessage());
				}
				
			}
		});
		
		binding.buttonCrop.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View _view) {
				final android.widget.EditText edittext1 = findViewById(R.id.edittext1);
				final android.widget.ImageView imageview1 = findViewById(R.id.imageview1);
				
				// Step 1: Base original image path retrieve karein
				String tagData = (edittext1.getTag() != null) ? edittext1.getTag().toString() : "";
				final String originalPath;
				
				// Agar tag mein pehle se coordinates formatted hain, toh original path extract karein
				if (tagData.contains(",")) {
					String[] parts = tagData.split(",");
					originalPath = (parts.length > 4) ? parts[4] : tagData;
				} else {
					originalPath = tagData;
				}
				
				if (originalPath.isEmpty() || !new java.io.File(originalPath).exists()) {
					SketchwareUtil.showMessage(getApplicationContext(), "Pehle image select karein!");
				} else {
					try {
						final android.graphics.Bitmap baseBitmap = android.graphics.BitmapFactory.decodeFile(originalPath);
						if (baseBitmap == null) {
							SketchwareUtil.showMessage(getApplicationContext(), "Image load nahi ho saki!");
							return;
						}
						
						imageview1.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
						SketchwareUtil.showMessage(getApplicationContext(), "Corners se drag karke crop area adjust karein");
						
						imageview1.setOnTouchListener(new android.view.View.OnTouchListener() {
							// Initial Crop Rect Coordinates
							float cropLeft = 100, cropTop = 150, cropRight = 0, cropBottom = 0;
							float lastX, lastY;
							int activeHandle = 0; // 0: None, 1: Top-Left, 2: Top-Right, 3: Bottom-Left, 4: Bottom-Right, 5: Center Drag
							
							boolean isInitialized = false;
							
							@Override
							public boolean onTouch(android.view.View v, android.view.MotionEvent event) {
								int viewW = imageview1.getWidth();
								int viewH = imageview1.getHeight();
								
								if (!isInitialized && viewW > 0 && viewH > 0) {
									cropLeft = viewW * 0.1f;
									cropTop = viewH * 0.1f;
									cropRight = viewW * 0.9f;
									cropBottom = viewH * 0.9f;
									isInitialized = true;
								}
								
								float x = event.getX();
								float y = event.getY();
								
								switch (event.getAction()) {
									case android.view.MotionEvent.ACTION_DOWN:
									lastX = x;
									lastY = y;
									activeHandle = getTouchedHandle(x, y);
									return true;
									
									case android.view.MotionEvent.ACTION_MOVE:
									float dx = x - lastX;
									float dy = y - lastY;
									
									// WhatsApp Style Handles Movement
									if (activeHandle == 1) { cropLeft += dx; cropTop += dy; }
									else if (activeHandle == 2) { cropRight += dx; cropTop += dy; }
									else if (activeHandle == 3) { cropLeft += dx; cropBottom += dy; }
									else if (activeHandle == 4) { cropRight += dx; cropBottom += dy; }
									else if (activeHandle == 5) { 
										cropLeft += dx; cropRight += dx; 
										cropTop += dy; cropBottom += dy; 
									}
									
									// Bounds Sanitization
									cropLeft = Math.max(10, Math.min(cropLeft, cropRight - 80));
									cropRight = Math.min(viewW - 10, Math.max(cropRight, cropLeft + 80));
									cropTop = Math.max(10, Math.min(cropTop, cropBottom - 80));
									cropBottom = Math.min(viewH - 10, Math.max(cropBottom, cropTop + 80));
									
									lastX = x;
									lastY = y;
									
									// Redraw WhatsApp Overlay Frame
									drawWhatsAppOverlay(baseBitmap, viewW, viewH);
									return true;
									
									case android.view.MotionEvent.ACTION_UP:
									activeHandle = 0;
									return true;
								}
								return false;
							}
							
							private int getTouchedHandle(float x, float y) {
								float touchRadius = 70.0f; // Easy touch target
								if (Math.hypot(x - cropLeft, y - cropTop) < touchRadius) return 1; // Top-Left
								if (Math.hypot(x - cropRight, y - cropTop) < touchRadius) return 2; // Top-Right
								if (Math.hypot(x - cropLeft, y - cropBottom) < touchRadius) return 3; // Bottom-Left
								if (Math.hypot(x - cropRight, y - cropBottom) < touchRadius) return 4; // Bottom-Right
								if (x > cropLeft && x < cropRight && y > cropTop && y < cropBottom) return 5; // Center Move
								return 0;
							}
							
							private void drawWhatsAppOverlay(android.graphics.Bitmap original, int viewW, int viewH) {
								android.graphics.Bitmap tempBitmap = original.copy(original.getConfig(), true);
								android.graphics.Canvas canvas = new android.graphics.Canvas(tempBitmap);
								
								float scaleX = (float) original.getWidth() / viewW;
								float scaleY = (float) original.getHeight() / viewH;
								
								float imgLeft = cropLeft * scaleX;
								float imgTop = cropTop * scaleY;
								float imgRight = cropRight * scaleX;
								float imgBottom = cropBottom * scaleY;
								
								// 1. Dark Overlay (Dimmed outside region)
								android.graphics.Paint darkPaint = new android.graphics.Paint();
								darkPaint.setColor(android.graphics.Color.argb(140, 0, 0, 0));
								
								canvas.drawRect(0, 0, original.getWidth(), imgTop, darkPaint); // Top
								canvas.drawRect(0, imgTop, imgLeft, imgBottom, darkPaint); // Left
								canvas.drawRect(imgRight, imgTop, original.getWidth(), imgBottom, darkPaint); // Right
								canvas.drawRect(0, imgBottom, original.getWidth(), original.getHeight(), darkPaint); // Bottom
								
								// 2. Main Selection Thin Border Box
								android.graphics.Paint borderPaint = new android.graphics.Paint();
								borderPaint.setColor(android.graphics.Color.WHITE);
								borderPaint.setStyle(android.graphics.Paint.Style.STROKE);
								borderPaint.setStrokeWidth(2.0f * scaleX);
								
								canvas.drawRect(imgLeft, imgTop, imgRight, imgBottom, borderPaint);
								
								// 3. 3x3 Grid Lines
								android.graphics.Paint gridPaint = new android.graphics.Paint();
								gridPaint.setColor(android.graphics.Color.argb(100, 255, 255, 255));
								gridPaint.setStyle(android.graphics.Paint.Style.STROKE);
								gridPaint.setStrokeWidth(1.2f * scaleX);
								
								float gridW = (imgRight - imgLeft) / 3;
								float gridH = (imgBottom - imgTop) / 3;
								
								// Vertical Lines
								canvas.drawLine(imgLeft + gridW, imgTop, imgLeft + gridW, imgBottom, gridPaint);
								canvas.drawLine(imgLeft + (gridW * 2), imgTop, imgLeft + (gridW * 2), imgBottom, gridPaint);
								
								// Horizontal Lines
								canvas.drawLine(imgLeft, imgTop + gridH, imgRight, imgTop + gridH, gridPaint);
								canvas.drawLine(imgLeft, imgTop + (gridH * 2), imgRight, imgTop + (gridH * 2), gridPaint);
								
								// 4. Thick White Corner Handles
								android.graphics.Paint handlePaint = new android.graphics.Paint();
								handlePaint.setColor(android.graphics.Color.WHITE);
								handlePaint.setStyle(android.graphics.Paint.Style.STROKE);
								handlePaint.setStrokeWidth(6.0f * scaleX);
								
								float hLen = 35.0f * scaleX; // Corner length
								
								// Top-Left
								canvas.drawLine(imgLeft, imgTop, imgLeft + hLen, imgTop, handlePaint);
								canvas.drawLine(imgLeft, imgTop, imgLeft, imgTop + hLen, handlePaint);
								
								// Top-Right
								canvas.drawLine(imgRight, imgTop, imgRight - hLen, imgTop, handlePaint);
								canvas.drawLine(imgRight, imgTop, imgRight, imgTop + hLen, handlePaint);
								
								// Bottom-Left
								canvas.drawLine(imgLeft, imgBottom, imgLeft + hLen, imgBottom, handlePaint);
								canvas.drawLine(imgLeft, imgBottom, imgLeft, imgBottom - hLen, handlePaint);
								
								// Bottom-Right
								canvas.drawLine(imgRight, imgBottom, imgRight - hLen, imgBottom, handlePaint);
								canvas.drawLine(imgRight, imgBottom, imgRight, imgBottom - hLen, handlePaint);
								
								imageview1.setImageBitmap(tempBitmap);
								
								// Crop coordinates + originalPath store karein for clean PDF conversion
								edittext1.setTag(cropLeft + "," + cropTop + "," + cropRight + "," + cropBottom + "," + originalPath);
							}
						});
						
						// Trigger initial overlay rendering
						imageview1.post(new Runnable() {
							@Override
							public void run() {
								imageview1.dispatchTouchEvent(android.view.MotionEvent.obtain(0, 0, android.view.MotionEvent.ACTION_MOVE, 0, 0, 0));
							}
						});
						
					} catch (Exception e) {
						SketchwareUtil.showMessage(getApplicationContext(), "Error: " + e.getMessage());
					}
				}
				
			}
		});
		
		binding.button4.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View _view) {
				final android.widget.EditText edittext1 = findViewById(R.id.edittext1);
				final android.widget.ImageView imageview1 = findViewById(R.id.imageview1);
				
				// 1. EditText ko clear kar dein aur uska text empty kar dein
				edittext1.setText("");
				
				// 2. EditText ka Tag (jo crop coordinates ya original path store karta hai) usko null kar dein
				edittext1.setTag(null);
				
				// 3. ImageView ki image ko remove kar ke default/empty kar dein
				imageview1.setImageResource(0); // Agar koi default placeholder icon lagana ho toh R.drawable.ic_image de sakte hain
				imageview1.setTag(null);
				
				// 4. User ko message show kar dein ke app reset ho chuki hai
				SketchwareUtil.showMessage(getApplicationContext(), "App successfully reset!");
				
			}
		});
	}
	
	private void initializeLogic() {
		// 1. Views ko initialize karein
		final android.widget.Button button1 = findViewById(R.id.button1);
		final android.widget.Button button2 = findViewById(R.id.button2);
		final android.widget.EditText edittext1 = findViewById(R.id.edittext1);
		
		// 2. btnBg1 Define karein (Button 1 Background - e.g. Blue Rounded)
		android.graphics.drawable.GradientDrawable btnBg1 = new android.graphics.drawable.GradientDrawable();
		btnBg1.setColor(0xFF2196F3); // Blue Color
		btnBg1.setCornerRadius(20f);  // Rounded Corners
		
		// 3. btnBg2 Define karein (Button 2 Background - e.g. Green Rounded)
		android.graphics.drawable.GradientDrawable btnBg2 = new android.graphics.drawable.GradientDrawable();
		btnBg2.setColor(0xFF4CAF50); // Green Color
		btnBg2.setCornerRadius(20f);
		
		// 4. editBg Define karein (EditText Background - White Fill + Grey Border)
		android.graphics.drawable.GradientDrawable editBg = new android.graphics.drawable.GradientDrawable();
		editBg.setColor(0xFFFFFFFF); // White Fill
		editBg.setStroke(2, 0xFFCCCCCC); // 2dp Grey Border
		editBg.setCornerRadius(15f);
		
		// 5. Backgrounds aur Text styling apply karein
		if (button1 != null) {
			button1.setBackground(btnBg1);
			button1.setTextColor(android.graphics.Color.WHITE);
		}
		
		if (button2 != null) {
			button2.setBackground(btnBg2);
			button2.setTextColor(android.graphics.Color.WHITE);
		}
		
		if (edittext1 != null) {
			edittext1.setBackground(editBg);
			edittext1.setPadding(30, 20, 30, 20); // Inner spacing
		}
		
	}
	
	@Override
	protected void onActivityResult(int _requestCode, int _resultCode, Intent _data) {
		super.onActivityResult(_requestCode, _resultCode, _data);
		if (_requestCode == 101 && _resultCode == RESULT_OK && _data != null) {
			final android.widget.ImageView imageview1 = findViewById(R.id.imageview1);
			final android.widget.EditText edittext1 = findViewById(R.id.edittext1);
			
			android.net.Uri uri = _data.getData();
			if (uri != null) {
				try {
					java.io.InputStream inputStream = getContentResolver().openInputStream(uri);
					android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeStream(inputStream);
					if (inputStream != null) inputStream.close();
					
					if (bitmap != null) {
						imageview1.setImageBitmap(bitmap);
						
						java.io.File file = new java.io.File(getCacheDir(), "selected_img.jpg");
						java.io.FileOutputStream fos = new java.io.FileOutputStream(file);
						bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, fos);
						fos.flush();
						fos.close();
						
						edittext1.setTag(file.getAbsolutePath());
						SketchwareUtil.showMessage(getApplicationContext(), "Image Selected!");
					}
				} catch (Exception e) {
					SketchwareUtil.showMessage(getApplicationContext(), "Error: " + e.getMessage());
				}
			}
		}
		
		switch (_requestCode) {
			case REQ_CD_FP:
			if (_resultCode == Activity.RESULT_OK) {
				ArrayList<String> _filePath = new ArrayList<>();
				if (_data != null) {
					if (_data.getClipData() != null) {
						for (int _index = 0; _index < _data.getClipData().getItemCount(); _index++) {
							ClipData.Item _item = _data.getClipData().getItemAt(_index);
							_filePath.add(FileUtil.convertUriToFilePath(getApplicationContext(), _item.getUri()));
						}
					}
					else {
						_filePath.add(FileUtil.convertUriToFilePath(getApplicationContext(), _data.getData()));
					}
				}
				if (_filePath != null && !_filePath.isEmpty()) {
					String pathOrUri = _filePath.get(0);
					final android.widget.ImageView imageview1 = findViewById(R.id.imageview1);
					final android.widget.EditText edittext1 = findViewById(R.id.edittext1);
					
					try {
						android.graphics.Bitmap bitmap = null;
						
						if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
							// Universal Stream Reader (Android 10/11/12/13/14/15 Supported)
							android.net.Uri uri = android.net.Uri.parse(pathOrUri);
							java.io.InputStream inputStream = getContentResolver().openInputStream(uri);
							bitmap = android.graphics.BitmapFactory.decodeStream(inputStream);
							if (inputStream != null) {
								inputStream.close();
							}
						} else {
							// Direct File Path Reader
							bitmap = android.graphics.BitmapFactory.decodeFile(pathOrUri);
						}
						
						if (bitmap != null) {
							// 1. ImageView par show karein
							imageview1.setImageBitmap(bitmap);
							
							// 2. Cache folder mein save karein (Cropping aur PDF ke liye)
							java.io.File file = new java.io.File(getCacheDir(), "selected_img.jpg");
							java.io.FileOutputStream fos = new java.io.FileOutputStream(file);
							bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, fos);
							fos.flush();
							fos.close();
							
							// 3. Path Tag mein save karein
							edittext1.setTag(file.getAbsolutePath());
							SketchwareUtil.showMessage(getApplicationContext(), "Image Loaded Successfully!");
						} else {
							SketchwareUtil.showMessage(getApplicationContext(), "Failed to load image structure.");
						}
						
					} catch (Exception e) {
						SketchwareUtil.showMessage(getApplicationContext(), "Error: " + e.getMessage());
					}
				}
				
			}
			else {
				
			}
			break;
			default:
			break;
		}
	}
	
}