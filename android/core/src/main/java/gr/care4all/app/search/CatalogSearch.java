package gr.care4all.app.search;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.model.ServiceCategory;

/**
 * Η ενιαία αναζήτηση: το ίδιο κείμενο βρίσκει υπηρεσίες και καταστήματα.
 *
 * Κάθε λέξη του χρήστη συγκρίνεται με την αρχή των λέξεων, ώστε το «Ρίο» να βρίσκει την περιοχή
 * και όχι κάθε «κομμωτήριο». Από όσα ταιριάζουν:
 *   1. μένουν εκείνα που έχουν τις περισσότερες λέξεις, π.χ. για «Στοά Barber» μόνο η Στοά,
 *   2. προηγούνται όσα τις έχουν στο όνομα, μετά στην κατηγορία και τέλος στη διεύθυνση.
 * Τα κείμενα χωρίζονται σε λέξεις μία φορά, όταν δημιουργείται το αντικείμενο. Έτσι η αναζήτηση
 * είναι γρήγορη και μπορεί να τρέχει σε κάθε γράμμα που γράφει ο χρήστης.
 */
public class CatalogSearch {

    /** Συνδέουν λέξεις χωρίς να λένε τι ψάχνει ο χρήστης, π.χ. «κουρείο στο Ρίο». */
    private static final List<String> IGNORED_WORDS =
            TextSearch.wordsOf("και με για σε στο στον στη στην στα");

    private final List<Entry<Service>> services = new ArrayList<>();
    private final List<Entry<Branch>> branches = new ArrayList<>();

    /** Σε ισοβαθμία τα αποτελέσματα κρατούν τη σειρά που έχουν σε αυτές τις λίστες. */
    public CatalogSearch(List<Service> services, List<Branch> branches) {
        for (Service service : services) {
            StringBuilder topics = new StringBuilder();
            for (ServiceCategory category : service.getCategories()) {
                topics.append(CategoryWords.of(category).topic).append(' ');
            }
            this.services.add(new Entry<>(service,
                    service.getName() + " " + service.getShortName(), topics.toString()));
        }
        for (Branch branch : branches) {
            CategoryWords words = CategoryWords.of(branch.getCategory());
            this.branches.add(new Entry<>(branch, branch.getName(),
                    words.topic + " " + words.branchType,
                    branch.getArea() + " " + branch.getAddress()));
        }
    }

    public CatalogMatches find(String text) {
        List<String> words = TextSearch.wordsOf(text);
        if (words.size() > 1) {
            words.removeAll(IGNORED_WORDS);
        }
        CatalogMatches matches = find(words, false);
        // Αν τίποτα δεν αρχίζει έτσι, ψάχνουμε και μέσα στις λέξεις: «αλώνια» στα Ψηλαλώνια.
        return matches.isEmpty() ? find(words, true) : matches;
    }

    private CatalogMatches find(List<String> words, boolean insideWords) {
        int mostWords = 1;
        for (Entry<Service> service : services) {
            mostWords = Math.max(mostWords, service.countWords(words, insideWords));
        }
        for (Entry<Branch> branch : branches) {
            mostWords = Math.max(mostWords, branch.countWords(words, insideWords));
        }
        return new CatalogMatches(select(services, words, insideWords, mostWords),
                select(branches, words, insideWords, mostWords));
    }

    /** Όσα έχουν τόσες από τις λέξεις, με πρώτα όσα τις έχουν στο όνομά τους. */
    private static <T> List<T> select(List<Entry<T>> entries, List<String> words,
                                      boolean insideWords, int wantedWords) {
        // Το TreeMap κρατά τα κλειδιά του ταξινομημένα από το μικρότερο προς το μεγαλύτερο.
        Map<Integer, List<T>> byDistance = new TreeMap<>();
        for (Entry<T> entry : entries) {
            if (entry.countWords(words, insideWords) == wantedWords) {
                byDistance.computeIfAbsent(entry.distanceFromName(words, insideWords),
                        distance -> new ArrayList<>()).add(entry.item);
            }
        }
        List<T> selected = new ArrayList<>();
        for (List<T> items : byDistance.values()) {
            selected.addAll(items);
        }
        return selected;
    }

    /** Μία υπηρεσία ή ένα κατάστημα, με τις λέξεις του έτοιμες για σύγκριση. */
    private static class Entry<T> {

        private static final int MISSING = -1;

        final T item;
        /** Από το πιο σημαντικό κείμενο προς το λιγότερο: όνομα, κατηγορία, διεύθυνση. */
        private final List<List<String>> texts = new ArrayList<>();

        Entry(T item, String... texts) {
            this.item = item;
            for (String text : texts) {
                this.texts.add(TextSearch.wordsOf(text));
            }
        }

        /** Πόσες από τις λέξεις του χρήστη υπάρχουν σε κάποιο από τα κείμενα. */
        int countWords(List<String> words, boolean insideWords) {
            int count = 0;
            for (String word : words) {
                count += findText(word, insideWords) == MISSING ? 0 : 1;
            }
            return count;
        }

        /** 0 αν βρέθηκαν όλες στο όνομα. Μεγαλώνει όσο βρίσκονται σε λιγότερο σημαντικά κείμενα. */
        int distanceFromName(List<String> words, boolean insideWords) {
            int distance = 0;
            for (String word : words) {
                distance += Math.max(0, findText(word, insideWords));
            }
            return distance;
        }

        /** Ο αριθμός του πρώτου κειμένου που έχει τη λέξη ή MISSING. */
        private int findText(String word, boolean insideWords) {
            for (int i = 0; i < texts.size(); i++) {
                for (String candidate : texts.get(i)) {
                    if (insideWords ? candidate.contains(word) : candidate.startsWith(word)) {
                        return i;
                    }
                }
            }
            return MISSING;
        }
    }
}
