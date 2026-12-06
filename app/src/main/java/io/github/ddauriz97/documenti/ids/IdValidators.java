package io.github.ddauriz97.documenti.ids;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Controlli di formato e cifre di controllo dei principali numeri personali
 * (codici fiscali, numeri di previdenza, numeri di identità nazionali).
 *
 * Gli algoritmi seguono quelli pubblicati dalle autorità nazionali, come
 * implementati anche in python-stdnum. Il controllo serve solo ad avvisare
 * di un probabile errore di battitura: non blocca mai il salvataggio.
 *
 * Scritto in Java puro (senza dipendenze Android) per poterlo testare
 * anche fuori dal telefono.
 */
public final class IdValidators {

    /** Nessun controllo disponibile per questo tipo. */
    public static final int UNCHECKED = 0;
    /** Formato e cifre di controllo corretti. */
    public static final int VALID = 1;
    /** Lunghezza o caratteri non corretti. */
    public static final int BAD_FORMAT = 2;
    /** Formato corretto ma cifra di controllo sbagliata. */
    public static final int BAD_CHECKSUM = 3;

    private IdValidators() {
    }

    /** Toglie spazi, trattini, punti e barre e porta in maiuscolo. */
    public static String compact(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : raw.toUpperCase(Locale.ROOT).toCharArray()) {
            if (c == ' ' || c == '-' || c == '.' || c == '/' || c == '\t' || c == ':') continue;
            sb.append(c);
        }
        return sb.toString();
    }

    public static int check(String type, String raw) {
        if ("FI_HETU".equals(type)) {
            // Nel codice finlandese il trattino indica il secolo: non va tolto.
            String hetu = raw == null ? "" : raw.toUpperCase(Locale.ROOT).replace(" ", "");
            return hetu.isEmpty() ? UNCHECKED : fiHetu(hetu);
        }
        String n = compact(raw);
        if (n.isEmpty()) return UNCHECKED;
        switch (type) {
            case "AT_SVNR": return atSvnr(n);
            case "BE_NN": return beNn(n);
            case "BG_EGN": return weighted(n, 10, new int[]{2, 4, 8, 5, 10, 9, 7, 3, 6}, 11, true);
            case "HR_OIB": return digits(n, 11) ? (mod11_10(n) ? VALID : BAD_CHECKSUM) : BAD_FORMAT;
            case "CZ_RC":
            case "SK_RC": return czRc(n);
            case "DK_CPR": return digits(n, 10) && validDdMm(n) ? VALID : BAD_FORMAT;
            case "EE_IK":
            case "LT_AK": return eeIk(n);
            case "FI_HETU": return fiHetu(n);
            case "FR_NIR": return frNir(n);
            case "DE_IDNR": return deIdnr(n);
            case "DE_SVNR": return regex(n, "^\\d{8}[A-Z]\\d{3}$");
            case "DE_KVNR": return regex(n, "^[A-Z]\\d{9}$");
            case "GR_AMKA": return digits(n, 11) ? (luhn(n) ? VALID : BAD_CHECKSUM) : BAD_FORMAT;
            case "GR_AFM": return grAfm(n);
            case "HU_TAJ": return huTaj(n);
            case "IE_PPS": return iePps(n);
            case "IS_KT": return isKennitala(n);
            case "LV_PK": return regex(n, "^\\d{11}$");
            case "LU_MATRICULE": return regex(n, "^\\d{13}$");
            case "MT_ID": return regex(n, "^\\d{1,7}[MGAPLHBZ]$");
            case "NL_BSN": return nlBsn(n);
            case "NO_FNR": return noFnr(n);
            case "PL_PESEL": return weighted(n, 11, new int[]{1, 3, 7, 9, 1, 3, 7, 9, 1, 3}, 10, false);
            case "PT_NIF": return ptNif(n);
            case "PT_NISS": return regex(n, "^[12]\\d{10}$");
            case "PT_SNS": return regex(n, "^\\d{9}$");
            case "RO_CNP": return roCnp(n);
            case "SI_EMSO": return siEmso(n);
            case "ES_DNI": return esDni(n);
            case "ES_NSS": return regex(n, "^\\d{12}$");
            case "SE_PNR": return sePnr(n);
            case "CH_AHV": return chAhv(n);
            case "GB_NINO": return regex(n, "^[A-CEGHJ-PR-TW-Z][A-CEGHJ-NPR-TW-Z]\\d{6}[A-D]$");
            case "GB_NHS": return gbNhs(n);
            case "TR_TCKN": return trTckn(n);
            case "US_SSN": return usSsn(n);
            case "US_ITIN": return usItin(n);
            case "CA_SIN": return digits(n, 9) ? (luhn(n) ? VALID : BAD_CHECKSUM) : BAD_FORMAT;
            case "MX_CURP": return mxCurp(n);
            case "BR_CPF": return brCpf(n);
            case "AR_DNI": return regex(n, "^\\d{7,8}$");
            case "CL_RUT": return clRut(n);
            case "CO_CC": return regex(n, "^\\d{6,10}$");
            case "IN_AADHAAR": return inAadhaar(n);
            case "IN_PAN": return regex(n, "^[A-Z]{5}\\d{4}[A-Z]$");
            case "IN_EPIC": return regex(n, "^[A-Z]{3}\\d{7}$");
            case "CN_RIC": return cnRic(n);
            case "JP_MYNUMBER": return jpMyNumber(n);
            case "KR_RRN": return krRrn(n);
            case "AU_TFN": return auTfn(n);
            case "AU_MEDICARE": return auMedicare(n);
            case "ZA_ID": return digits(n, 13) ? (luhn(n) ? VALID : BAD_CHECKSUM) : BAD_FORMAT;
            case "ID_NIK": return regex(n, "^\\d{16}$");
            case "PK_CNIC": return regex(n, "^\\d{13}$");
            case "SG_NRIC": return regex(n, "^[STFGM]\\d{7}[A-Z]$");
            case "NG_NIN": return regex(n, "^\\d{11}$");
            case "VN_CCCD": return regex(n, "^\\d{12}$");
            case "PH_PSN": return regex(n, "^\\d{12}$");
            default: return UNCHECKED;
        }
    }

    // ---------- Aiuti ----------

    private static boolean digits(String n, int length) {
        if (n.length() != length) return false;
        for (int i = 0; i < n.length(); i++) if (!Character.isDigit(n.charAt(i)) || n.charAt(i) > '9') return false;
        return true;
    }

    private static boolean allDigits(String n) {
        if (n.isEmpty()) return false;
        for (int i = 0; i < n.length(); i++) if (n.charAt(i) < '0' || n.charAt(i) > '9') return false;
        return true;
    }

    private static int d(String n, int i) {
        return n.charAt(i) - '0';
    }

    private static int regex(String n, String pattern) {
        return Pattern.matches(pattern, n) ? VALID : BAD_FORMAT;
    }

    /** Somma pesata delle prime cifre, resto [mod] (eventualmente %10) confrontato con l'ultima cifra. */
    private static int weighted(String n, int length, int[] weights, int mod, boolean mod11Then10) {
        if (!digits(n, length)) return BAD_FORMAT;
        int sum = 0;
        for (int i = 0; i < weights.length; i++) sum += weights[i] * d(n, i);
        int check;
        if (mod == 10) {
            check = (10 - sum % 10) % 10;
        } else {
            check = sum % mod;
            if (mod11Then10) check = check % 10;
        }
        return check == d(n, length - 1) ? VALID : BAD_CHECKSUM;
    }

    private static boolean luhn(String n) {
        int sum = 0;
        boolean dbl = false;
        for (int i = n.length() - 1; i >= 0; i--) {
            int v = d(n, i);
            if (dbl) {
                v *= 2;
                if (v > 9) v -= 9;
            }
            sum += v;
            dbl = !dbl;
        }
        return sum % 10 == 0;
    }

    /** ISO 7064 MOD 11,10. */
    private static boolean mod11_10(String n) {
        int check = 5;
        for (int i = 0; i < n.length(); i++) {
            check = (((check == 0 ? 10 : check) * 2) % 11 + d(n, i)) % 10;
        }
        return check == 1;
    }

    private static boolean validDdMm(String n) {
        int day = Integer.parseInt(n.substring(0, 2));
        int month = Integer.parseInt(n.substring(2, 4));
        return day >= 1 && day <= 31 && month >= 1 && month <= 12;
    }

    // ---------- Paesi ----------

    private static int atSvnr(String n) {
        if (!digits(n, 10) || n.charAt(0) == '0') return BAD_FORMAT;
        int[] w = {3, 7, 9, 0, 5, 8, 4, 2, 1, 6};
        int sum = 0;
        for (int i = 0; i < 10; i++) sum += w[i] * d(n, i);
        return sum % 11 == d(n, 3) ? VALID : BAD_CHECKSUM;
    }

    private static int beNn(String n) {
        if (!digits(n, 11)) return BAD_FORMAT;
        long body = Long.parseLong(n.substring(0, 9));
        int check = Integer.parseInt(n.substring(9));
        if (97 - (body % 97) == check) return VALID;
        long body2000 = Long.parseLong("2" + n.substring(0, 9));
        return 97 - (body2000 % 97) == check ? VALID : BAD_CHECKSUM;
    }

    private static int czRc(String n) {
        if (!allDigits(n) || (n.length() != 9 && n.length() != 10)) return BAD_FORMAT;
        if (n.length() == 9) return VALID;
        long body = Long.parseLong(n.substring(0, 9));
        return body % 11 % 10 == d(n, 9) ? VALID : BAD_CHECKSUM;
    }

    private static int eeIk(String n) {
        if (!digits(n, 11)) return BAD_FORMAT;
        int sum = 0;
        for (int i = 0; i < 10; i++) sum += ((i % 9) + 1) * d(n, i);
        int check = sum % 11;
        if (check == 10) {
            sum = 0;
            for (int i = 0; i < 10; i++) sum += (((i + 2) % 9) + 1) * d(n, i);
            check = sum % 11;
        }
        return check % 10 == d(n, 10) ? VALID : BAD_CHECKSUM;
    }

    private static int fiHetu(String n) {
        if (!Pattern.matches("^[0123]\\d[01]\\d\\d\\d[-+ABCDEFYXWVU]\\d{3}[0-9ABCDEFHJKLMNPRSTUVWXY]$", n)) return BAD_FORMAT;
        String body = n.substring(0, 6) + n.substring(7, 10);
        String alphabet = "0123456789ABCDEFHJKLMNPRSTUVWXY";
        return alphabet.charAt((int) (Long.parseLong(body) % 31)) == n.charAt(10) ? VALID : BAD_CHECKSUM;
    }

    private static int frNir(String n) {
        if (n.length() != 15) return BAD_FORMAT;
        String dept = n.substring(5, 7);
        String body = n;
        if (dept.equals("2A")) body = n.substring(0, 5) + "19" + n.substring(7);
        else if (dept.equals("2B")) body = n.substring(0, 5) + "18" + n.substring(7);
        if (!allDigits(body)) return BAD_FORMAT;
        long value = Long.parseLong(body.substring(0, 13));
        return 97 - (value % 97) == Integer.parseInt(body.substring(13)) ? VALID : BAD_CHECKSUM;
    }

    private static int deIdnr(String n) {
        if (!digits(n, 11) || n.charAt(0) == '0') return BAD_FORMAT;
        int[] counts = new int[10];
        for (int i = 0; i < 10; i++) counts[d(n, i)]++;
        int repeated = 0;
        int times = 0;
        for (int c : counts) {
            if (c > 1) {
                repeated++;
                times = c;
            }
        }
        if (repeated != 1 || (times != 2 && times != 3)) return BAD_FORMAT;
        return mod11_10(n) ? VALID : BAD_CHECKSUM;
    }

    private static int grAfm(String n) {
        if (!digits(n, 9)) return BAD_FORMAT;
        int sum = 0;
        for (int i = 0; i < 8; i++) sum += d(n, i) << (8 - i);
        return sum % 11 % 10 == d(n, 8) ? VALID : BAD_CHECKSUM;
    }

    private static int huTaj(String n) {
        if (!digits(n, 9)) return BAD_FORMAT;
        int sum = 0;
        for (int i = 0; i < 8; i++) sum += d(n, i) * (i % 2 == 0 ? 3 : 7);
        return sum % 10 == d(n, 8) ? VALID : BAD_CHECKSUM;
    }

    private static int iePps(String n) {
        if (!Pattern.matches("^\\d{7}[A-W][ABHWTX]?$", n)) return BAD_FORMAT;
        String alphabet = "WABCDEFGHIJKLMNOPQRSTUV";
        int sum = 0;
        for (int i = 0; i < 7; i++) sum += (8 - i) * d(n, i);
        if (n.length() == 9 && "ABH".indexOf(n.charAt(8)) >= 0) {
            sum += 9 * alphabet.indexOf(n.charAt(8));
        }
        return alphabet.charAt(sum % 23) == n.charAt(7) ? VALID : BAD_CHECKSUM;
    }

    private static int isKennitala(String n) {
        if (!digits(n, 10)) return BAD_FORMAT;
        int[] w = {3, 2, 7, 6, 5, 4, 3, 2};
        int sum = 0;
        for (int i = 0; i < 8; i++) sum += w[i] * d(n, i);
        int check = (11 - sum % 11) % 11;
        if (check == 10) return BAD_CHECKSUM;
        return check == d(n, 8) ? VALID : BAD_CHECKSUM;
    }

    private static int nlBsn(String n) {
        if (n.length() == 8 && allDigits(n)) n = "0" + n;
        if (!digits(n, 9)) return BAD_FORMAT;
        int sum = 0;
        for (int i = 0; i < 8; i++) sum += (9 - i) * d(n, i);
        sum -= d(n, 8);
        return Math.floorMod(sum, 11) == 0 ? VALID : BAD_CHECKSUM;
    }

    private static int noFnr(String n) {
        if (!digits(n, 11)) return BAD_FORMAT;
        int[] w1 = {3, 7, 6, 1, 8, 9, 4, 5, 2};
        int[] w2 = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};
        int s1 = 0;
        for (int i = 0; i < 9; i++) s1 += w1[i] * d(n, i);
        int c1 = (11 - s1 % 11) % 11;
        int s2 = 0;
        for (int i = 0; i < 10; i++) s2 += w2[i] * d(n, i);
        int c2 = (11 - s2 % 11) % 11;
        return c1 == d(n, 9) && c2 == d(n, 10) ? VALID : BAD_CHECKSUM;
    }

    private static int ptNif(String n) {
        if (n.startsWith("PT")) n = n.substring(2);
        if (!digits(n, 9) || n.charAt(0) == '0') return BAD_FORMAT;
        int sum = 0;
        for (int i = 0; i < 8; i++) sum += (9 - i) * d(n, i);
        int check = Math.floorMod(11 - sum, 11) % 10;
        return check == d(n, 8) ? VALID : BAD_CHECKSUM;
    }

    private static int roCnp(String n) {
        if (!digits(n, 13) || n.charAt(0) == '0') return BAD_FORMAT;
        int[] w = {2, 7, 9, 1, 4, 6, 3, 5, 8, 2, 7, 9};
        int sum = 0;
        for (int i = 0; i < 12; i++) sum += w[i] * d(n, i);
        int check = sum % 11;
        if (check == 10) check = 1;
        return check == d(n, 12) ? VALID : BAD_CHECKSUM;
    }

    private static int siEmso(String n) {
        if (!digits(n, 13)) return BAD_FORMAT;
        int[] w = {7, 6, 5, 4, 3, 2, 7, 6, 5, 4, 3, 2};
        int sum = 0;
        for (int i = 0; i < 12; i++) sum += w[i] * d(n, i);
        return Math.floorMod(-sum, 11) % 10 == d(n, 12) ? VALID : BAD_CHECKSUM;
    }

    private static int esDni(String n) {
        String letters = "TRWAGMYFPDXBNJZSQVHLCKE";
        if (n.length() == 9 && "XYZ".indexOf(n.charAt(0)) >= 0) {
            n = "XYZ".indexOf(n.charAt(0)) + n.substring(1);
        }
        if (n.length() != 9 || !allDigits(n.substring(0, 8)) || !Character.isLetter(n.charAt(8))) return BAD_FORMAT;
        return letters.charAt(Integer.parseInt(n.substring(0, 8)) % 23) == n.charAt(8) ? VALID : BAD_CHECKSUM;
    }

    private static int sePnr(String raw) {
        // Accetta AAAAMMGGNNNN, AAMMGGNNNN (con o senza separatore, già tolto da compact).
        String n = raw.replace("+", "");
        if (!allDigits(n) || (n.length() != 10 && n.length() != 12)) return BAD_FORMAT;
        String ten = n.substring(n.length() - 10);
        int month = Integer.parseInt(ten.substring(2, 4));
        int day = Integer.parseInt(ten.substring(4, 6));
        if (month < 1 || month > 12 || day < 1 || day > 91) return BAD_FORMAT;
        return luhn(ten) ? VALID : BAD_CHECKSUM;
    }

    private static int chAhv(String n) {
        if (!digits(n, 13) || !n.startsWith("756")) return BAD_FORMAT;
        int sum = 0;
        for (int i = 0; i < 12; i++) sum += d(n, i) * (i % 2 == 0 ? 1 : 3);
        return (10 - sum % 10) % 10 == d(n, 12) ? VALID : BAD_CHECKSUM;
    }

    private static int gbNhs(String n) {
        if (!digits(n, 10)) return BAD_FORMAT;
        int sum = 0;
        for (int i = 0; i < 10; i++) sum += (10 - i) * d(n, i);
        return sum % 11 == 0 ? VALID : BAD_CHECKSUM;
    }

    private static int trTckn(String n) {
        if (!digits(n, 11) || n.charAt(0) == '0') return BAD_FORMAT;
        int s = 0;
        int plain = 0;
        for (int i = 0; i < 9; i++) {
            s += (i % 2 == 0 ? 3 : 1) * d(n, i);
            plain += d(n, i);
        }
        int c1 = Math.floorMod(10 - s, 10);
        int c2 = (c1 + plain) % 10;
        return c1 == d(n, 9) && c2 == d(n, 10) ? VALID : BAD_CHECKSUM;
    }

    private static int usSsn(String n) {
        if (!digits(n, 9)) return BAD_FORMAT;
        String area = n.substring(0, 3);
        String group = n.substring(3, 5);
        String serial = n.substring(5);
        if (area.equals("000") || area.equals("666") || area.charAt(0) == '9' || group.equals("00") || serial.equals("0000")) {
            return BAD_FORMAT;
        }
        return VALID;
    }

    private static int usItin(String n) {
        if (!digits(n, 9) || n.charAt(0) != '9') return BAD_FORMAT;
        int group = Integer.parseInt(n.substring(3, 5));
        return group >= 70 && group <= 99 && group != 89 && group != 93 ? VALID : BAD_FORMAT;
    }

    private static int mxCurp(String n) {
        if (!Pattern.matches("^[A-Z]{4}\\d{6}[A-Z]{6}[0-9A-Z]\\d$", n)) return BAD_FORMAT;
        String alphabet = "0123456789ABCDEFGHIJKLMN&OPQRSTUVWXYZ";
        int sum = 0;
        for (int i = 0; i < 17; i++) sum += alphabet.indexOf(n.charAt(i)) * (18 - i);
        return (10 - sum % 10) % 10 == d(n, 17) ? VALID : BAD_CHECKSUM;
    }

    private static int brCpf(String n) {
        if (!digits(n, 11)) return BAD_FORMAT;
        int s1 = 0;
        for (int i = 0; i < 9; i++) s1 += (10 - i) * d(n, i);
        int d1 = Math.floorMod(11 - s1, 11) % 10;
        int s2 = 0;
        for (int i = 0; i < 9; i++) s2 += (11 - i) * d(n, i);
        s2 += 2 * d1;
        int d2 = Math.floorMod(11 - s2, 11) % 10;
        return d1 == d(n, 9) && d2 == d(n, 10) ? VALID : BAD_CHECKSUM;
    }

    private static int clRut(String n) {
        if (!Pattern.matches("^\\d{7,8}[0-9K]$", n)) return BAD_FORMAT;
        String body = n.substring(0, n.length() - 1);
        int sum = 0;
        int factor = 2;
        for (int i = body.length() - 1; i >= 0; i--) {
            sum += d(body, i) * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int r = 11 - sum % 11;
        char expected = r == 11 ? '0' : r == 10 ? 'K' : (char) ('0' + r);
        return expected == n.charAt(n.length() - 1) ? VALID : BAD_CHECKSUM;
    }

    private static final int[][] VERHOEFF_D = {
        {0, 1, 2, 3, 4, 5, 6, 7, 8, 9}, {1, 2, 3, 4, 0, 6, 7, 8, 9, 5}, {2, 3, 4, 0, 1, 7, 8, 9, 5, 6},
        {3, 4, 0, 1, 2, 8, 9, 5, 6, 7}, {4, 0, 1, 2, 3, 9, 5, 6, 7, 8}, {5, 9, 8, 7, 6, 0, 4, 3, 2, 1},
        {6, 5, 9, 8, 7, 1, 0, 4, 3, 2}, {7, 6, 5, 9, 8, 2, 1, 0, 4, 3}, {8, 7, 6, 5, 9, 3, 2, 1, 0, 4},
        {9, 8, 7, 6, 5, 4, 3, 2, 1, 0},
    };
    private static final int[][] VERHOEFF_P = {
        {0, 1, 2, 3, 4, 5, 6, 7, 8, 9}, {1, 5, 7, 6, 2, 8, 3, 0, 9, 4}, {5, 8, 0, 3, 7, 9, 6, 1, 4, 2},
        {8, 9, 1, 6, 0, 4, 3, 5, 2, 7}, {9, 4, 5, 3, 1, 2, 6, 8, 7, 0}, {4, 2, 8, 6, 5, 7, 3, 9, 0, 1},
        {2, 7, 9, 3, 8, 0, 6, 4, 1, 5}, {7, 0, 4, 6, 9, 1, 3, 2, 5, 8},
    };

    private static int inAadhaar(String n) {
        if (!Pattern.matches("^[2-9]\\d{11}$", n)) return BAD_FORMAT;
        if (new StringBuilder(n).reverse().toString().equals(n)) return BAD_FORMAT;
        int c = 0;
        for (int i = 0; i < n.length(); i++) {
            int digit = d(n, n.length() - 1 - i);
            c = VERHOEFF_D[c][VERHOEFF_P[i % 8][digit]];
        }
        return c == 0 ? VALID : BAD_CHECKSUM;
    }

    private static int cnRic(String n) {
        if (n.length() != 18 || !allDigits(n.substring(0, 17))) return BAD_FORMAT;
        char last = n.charAt(17);
        if (!Character.isDigit(last) && last != 'X') return BAD_FORMAT;
        int[] w = {7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2};
        int sum = 0;
        for (int i = 0; i < 17; i++) sum += w[i] * d(n, i);
        int r = Math.floorMod(12 - sum % 11, 11);
        char expected = r == 10 ? 'X' : (char) ('0' + r);
        return expected == last ? VALID : BAD_CHECKSUM;
    }

    private static int jpMyNumber(String n) {
        if (!digits(n, 12)) return BAD_FORMAT;
        int[] w = {6, 5, 4, 3, 2, 7, 6, 5, 4, 3, 2};
        int sum = 0;
        for (int i = 0; i < 11; i++) sum += w[i] * d(n, i);
        return Math.floorMod(-sum, 11) % 10 == d(n, 11) ? VALID : BAD_CHECKSUM;
    }

    private static int krRrn(String n) {
        if (!digits(n, 13)) return BAD_FORMAT;
        int[] w = {2, 3, 4, 5, 6, 7, 8, 9, 2, 3, 4, 5};
        int sum = 0;
        for (int i = 0; i < 12; i++) sum += w[i] * d(n, i);
        return (11 - sum % 11) % 10 == d(n, 12) ? VALID : BAD_CHECKSUM;
    }

    private static int auTfn(String n) {
        if (!allDigits(n) || (n.length() != 8 && n.length() != 9)) return BAD_FORMAT;
        int[] w = {1, 4, 3, 7, 5, 8, 6, 9, 10};
        int sum = 0;
        for (int i = 0; i < n.length(); i++) sum += w[i] * d(n, i);
        return sum % 11 == 0 ? VALID : BAD_CHECKSUM;
    }

    private static int auMedicare(String n) {
        if (!allDigits(n) || (n.length() != 10 && n.length() != 11) || d(n, 0) < 2 || d(n, 0) > 6) return BAD_FORMAT;
        int[] w = {1, 3, 7, 9, 1, 3, 7, 9};
        int sum = 0;
        for (int i = 0; i < 8; i++) sum += w[i] * d(n, i);
        return sum % 10 == d(n, 8) ? VALID : BAD_CHECKSUM;
    }
}
