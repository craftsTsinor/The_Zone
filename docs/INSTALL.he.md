<div dir="rtl">

# איך להתקין ולהפעיל את The_Zone ב-Windows

[English](INSTALL.md) · **עברית** · [Русский](INSTALL.ru.md)

המדריך הזה מתקין במחשב Windows את Minecraft Java Edition, את טוען המודים NeoForge ואת המוד The_Zone.
עושים את זה פעם אחת. אחר כך, לגרסה חדשה של The_Zone צריך רק את שלב 7 ("עדכון The_Zone").

שמות הכפתורים כתובים באנגלית, כמו שהם מופיעים במשגר ובמשחק באנגלית. אם אצלך הם בשפה אחרת,
חפש את הכפתור עם אותה משמעות (למשל **Play** = "שחק").

מה צריך:

- מחשב עם Windows 10 או 11.
- חשבון Microsoft שקנה את **Minecraft: Java Edition** (באתר minecraft.net).
  שים לב: "Minecraft for Windows" / Bedrock הוא משחק אחר, ואי אפשר להריץ בו מודים.
- בערך חצי שעה וחיבור לאינטרנט.

הגרסאות המדויקות ש-The_Zone צריך כרגע:

| מה | גרסה |
|---|---|
| Minecraft Java | **26.4** (לא 26.4.1) |
| NeoForge (טוען המודים) | <span dir="ltr">**26.4.0.34-beta**</span> |
| Java (נחוצה רק כדי להריץ את המתקין של NeoForge) | 25 |

אם גרסה עתידית של The_Zone תצטרך גרסה אחרת של Minecraft או NeoForge, Claude יגיד לך וייתן קישור חדש למתקין.

---

## 1. התקנת ה-Minecraft Launcher (המשגר)

1. היכנס ל-<https://www.minecraft.net/download>.
2. הורד את ה-Minecraft Launcher ל-Windows והתקן אותו.
3. פתח את המשגר והתחבר עם חשבון ה-Microsoft שלך.

## 2. הפעלה אחת של Minecraft 26.4 רגיל

כך המשגר מוריד את קבצי המשחק, ובודקים שהכול עובד עוד לפני המודים.

1. במשגר, בצד, בחר **Minecraft: Java Edition**.
2. למעלה לחץ על הלשונית **Installations**, ואז **New installation**.
3. שם: `Minecraft 26.4`. גרסה: בחר מהרשימה **release 26.4** (לא 26.4.1).
4. לחץ **Create**. העבר את העכבר מעל ההתקנה החדשה ולחץ **Play**.
5. כשהמשחק מגיע למסך הפתיחה, לחץ **Quit Game**.
6. **סגור את ה-Minecraft Launcher לגמרי.**

## 3. התקנת Java

המתקין של NeoForge הוא תוכנת Java, אז Windows צריך Java כדי לפתוח אותו.
(למשחק עצמו יש Java משלו; זו נחוצה רק בשביל המתקין.)

1. היכנס ל-<https://adoptium.net/temurin/releases/?version=25&os=windows>.
2. הורד את **JRE**, קובץ **.msi** עבור **x64** (אם המחשב שלך הוא מחשב נייד עם מעבד ARM, בחר **aarch64**).
3. פתח את הקובץ שהורדת ולחץ **Next** לאורך ההתקנה. במסך עם רשימת הרכיבים, הרכיב
   **"Associate .jar"** בדרך כלל כבר מסומן. אם יש לידו **X** אדום, לחץ עליו ובחר
   **"Will be installed on local hard drive"**. אחר כך סיים את ההתקנה.

## 4. התקנת NeoForge

1. הורד את המתקין של NeoForge (קישור ישיר לגרסה המדויקת ש-The_Zone משתמש בה):

   <div dir="ltr">

   <https://maven.neoforged.net/releases/net/neoforged/neoforge/26.4.0.34-beta/neoforge-26.4.0.34-beta-installer.jar>

   </div>

   - אם הדפדפן מזהיר על הקובץ, שמור אותו. הקובץ מגיע מהאתר הרשמי של NeoForge.
     - **Chrome:** לחץ **Keep** (שמור).
     - **Edge** ("isn't commonly downloaded"): העבר את העכבר מעל ההורדה, לחץ **…**, ואז **Keep**,
       אחר כך **Show more**, ואז **Keep anyway**.
2. פתח את התיקייה **Downloads** (הורדות) ולחץ **לחיצה כפולה** על `neoforge-26.4.0.34-beta-installer.jar`.
   ייתכן ש-Windows מסתיר את הסיומת <span dir="ltr">`.jar`</span>, ואז הקובץ מופיע רק כ-`neoforge-26.4.0.34-beta-installer`.
   אם הורדת אותו פעמיים, ייתכן שהשם נגמר ב-<span dir="ltr">`(1)`</span>: קודם מחק את העותקים המיותרים.
   - אם נפתח חלון של NeoForge, עבור לסעיף 3.
   - אם לא קורה כלום, או שהקובץ נפתח כתיקיית ZIP או ב-WinRAR/7-Zip, הפעל אותו כך:
     1. בתיקיית ההורדות, לחץ על שורת הכתובת למעלה, כתוב `cmd` ולחץ **Enter**. ייפתח חלון שחור.
     2. כתוב את השורה הזו ולחץ **Enter**:

        <div dir="ltr">

        ```
        java -jar neoforge-26.4.0.34-beta-installer.jar
        ```

        </div>

     3. אם מופיעה הודעה ש-`java` לא מזוהה (is not recognized), הפעל מחדש את המחשב (כדי ש-Windows
        יכיר את ה-Java החדשה) ונסה שוב.
3. בחלון של NeoForge, ודא ש-**Install client** מסומן, ולחץ **Proceed** (או **OK**).
4. חכה עד שתופיע הודעה שההתקנה הצליחה (זה יכול לקחת כמה דקות), ולחץ **OK**.

## 5. יצירת פרופיל "The_Zone" במשגר

פרופיל נפרד שומר את העולמות וההגדרות של The_Zone בנפרד מה-Minecraft הרגיל שלך.

1. צור תיקייה ריקה <span dir="ltr">**C:\The_Zone**</span>: פתח **This PC** (המחשב הזה), ואז **Local Disk (C:)**, לחץ לחיצה ימנית
   על מקום ריק, בחר **New → Folder** (חדש ← תיקייה) וקרא לה `The_Zone`. (אל תשתמש בתיקייה "מסמכים": בהרבה
   מחשבים OneDrive מסנכרן אותה, וזה עלול להרוס קבצים של המשחק.)
2. פתח את ה-Minecraft Launcher, בחר **Minecraft: Java Edition**, ואז **Installations**.
3. ייתכן שתופיע התקנה חדשה בשם **NeoForge**. אפשר להשאיר אותה; ניצור התקנה משלנו.
   לחץ **New installation**.
4. שם: `The_Zone`.
5. גרסה: בחר <span dir="ltr">**release neoforge-26.4.0.34-beta**</span>. אם היא לא מופיעה, גלול ברשימה.
6. תיקיית המשחק (Game directory): לחץ **Browse** ובחר את התיקייה **C:\The_Zone** שיצרת.
7. (רשות, כדי שהמשחק ירוץ חלק יותר) לחץ **More options**. בשדה **JVM arguments** שנה את ההתחלה
   <span dir="ltr">`-Xmx2G`</span> ל-<span dir="ltr">`-Xmx6G`</span> אם יש במחשב 16 GB זיכרון או יותר, או ל-<span dir="ltr">`-Xmx4G`</span> אם יש 8 GB.
8. לחץ **Create**.
9. העבר את העכבר מעל **The_Zone** ולחץ **Play**. ההפעלה הראשונה איטית. אם המשגר מזהיר שההתקנה משתמשת במודים, לחץ שוב **Play**.
10. כשמגיעים למסך הפתיחה, לחץ **Quit Game**. כך נוצרת תיקייה בשם **mods** בתוך **C:\The_Zone**.

## 6. הוספת המוד The_Zone

1. הורד את קובץ ה-The_Zone החדש ביותר. השם שלו בערך כמו `the_zone-step-2.jar` (המספר הוא שלב הפיתוח).
   Claude מצרף אותו בשרשור של הפרויקט; הוא נמצא גם בקבצי הפרויקט תחת **rift / builds**.
   קח את הקובץ עם **מספר השלב הגבוה ביותר**: כל קובץ כבר כולל את כל השלבים הקודמים.
   אם הדפדפן מזהיר על הקובץ, שמור אותו כמו בשלב 4.
2. פתח את **C:\The_Zone\mods** והעתק לתוכה את קובץ ה-<span dir="ltr">`.jar`</span>.
   בתיקייה הזו צריך להיות **רק קובץ אחד** מסוג `the_zone-*.jar`.
3. במשגר, לחץ **Play** על ההתקנה **The_Zone**.
4. בדוק שזה עבד: במסך הפתיחה לחץ **Mods**. **The_Zone** צריך להופיע ברשימה.
5. לחץ **Singleplayer**, ואז **Create New World**, ושחק. כשנכנסים לעולם חדש, The_Zone מבקש לבחור רמת קושי.

## 7. עדכון The_Zone (כששלב חדש מוכן)

1. סגור את המשחק.
2. גבה את העולמות: העתק את התיקייה **C:\The_Zone\saves** למקום בטוח. The_Zone בשלבי פיתוח מוקדמים,
   וגרסה חדשה עלולה לשבור עולם ישן.
3. ב-**C:\The_Zone\mods**, מחק את קובץ ה-`the_zone-*.jar` הישן והעתק את החדש. אם שיחקת בגרסה הישנה שנקראה Rift,
   מחק גם כל קובץ `rift-*.jar` מתיקיות ה-mods: אסור ש-Rift ו-The_Zone ירוצו יחד.
4. רק אם Claude אמר שגרסת Minecraft או NeoForge השתנתה: הרץ את המתקין החדש של NeoForge מהקישור ש-Claude נתן
   (כמו בשלב 4), ואז במשגר ערוך (Edit) את ההתקנה **The_Zone** ובחר את גרסת NeoForge החדשה.
5. לחץ **Play**.

## אם משהו לא עובד

| בעיה | מה לעשות |
|---|---|
| המשחק נסגר או מציג מסך שגיאה בזמן הטעינה | ודא שבתיקייה `mods` יש רק `the_zone-*.jar` אחד, ושפרופיל The_Zone משתמש ב-<span dir="ltr">**neoforge-26.4.0.34-beta**</span>. |
| <span dir="ltr">"The_Zone requires neoforge …"</span>, או ש-The_Zone לא מופיע ברשימת **Mods** | הפרופיל על גרסה לא נכונה, או שהקובץ לא נמצא ב-<span dir="ltr">`C:\The_Zone\mods`</span>. ערוך (Edit) את ההתקנה **The_Zone** ובחר <span dir="ltr">**neoforge-26.4.0.34-beta**</span>. |
| NeoForge לא מופיע ברשימת הגרסאות | סגור את המשגר לגמרי, הרץ שוב את המתקין של NeoForge (שלב 4), ופתח את המשגר מחדש. |
| המתקין של NeoForge אומר שתיקיית Minecraft לא נמצאה | קודם הפעל Minecraft רגיל פעם אחת (שלב 2), סגור את המשגר, ונסה שוב. |
| משהו אחר | שלח ל-Claude את הקובץ **C:\The_Zone\logs\latest.log** (ואם המשחק קרס, גם את הקובץ החדש ביותר בתיקייה **C:\The_Zone\crash-reports**), ותאר מה עשית. |

</div>
