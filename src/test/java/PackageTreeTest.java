import model.Package;
import model.PackageTree;

public class PackageTreeTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static PackageTree tree(String... ids) {
        PackageTree tree = new PackageTree();
        for (String id : ids) {
            check(tree.insert(new Package(id, "Building " + id)),
                    "Insertion failed for " + id);
        }
        return tree;
    }

    private static void present(PackageTree tree, String... ids) {
        for (String id : ids) {
            Package parcel = tree.findById(id);
            check(parcel != null, "Missing package " + id);
            check(id.equals(parcel.getId()), "Incorrect package returned.");
            check(("Building " + id).equals(parcel.getDestination()),
                    "Destination changed for " + id);
        }
    }

    private static void delete(PackageTree tree, String id, String... remaining) {
        check(tree.deleteById(id), "Deletion failed for " + id);
        check(tree.findById(id) == null, "Deleted package is still present: " + id);
        present(tree, remaining);
    }

    public static void main(String[] args) {
        PackageTree empty = new PackageTree();
        check(empty.findById("M") == null, "Empty lookup should return null.");
        check(!empty.deleteById("M"), "Empty deletion should return false.");

        PackageTree indexed = tree("M", "G", "T");
        present(indexed, "M", "G", "T");
        check(!indexed.insert(new Package("M", "Changed destination")),
                "Duplicate insertion should fail.");
        present(indexed, "M", "G", "T");
        check(indexed.findById("X") == null, "Unknown lookup should return null.");
        check(!indexed.deleteById("X"), "Unknown deletion should return false.");
        present(indexed, "M", "G", "T");

        PackageTree leaves = tree("M", "G", "T", "D", "J", "R", "Z");
        delete(leaves, "D", "M", "G", "T", "J", "R", "Z");
        delete(leaves, "Z", "M", "G", "T", "J", "R");

        delete(tree("M", "G", "T", "D"), "G", "M", "T", "D");
        delete(tree("M", "G", "T", "J"), "G", "M", "T", "J");

        delete(tree("M", "G"), "M", "G");
        delete(tree("M", "T"), "M", "T");

        delete(tree("M", "G", "T", "Z"), "M", "G", "T", "Z");

        delete(tree("M", "G", "T", "R", "S", "Z"),
                "M", "G", "T", "R", "S", "Z");

        delete(tree("M", "G", "T", "D", "J", "I", "K"),
                "G", "M", "T", "D", "J", "I", "K");

        PackageTree single = tree("M");
        delete(single, "M");
        check(!single.deleteById("M"), "Repeated deletion should fail.");
        check(single.insert(new Package("G", "Building G")),
                "Insertion after emptying should succeed.");
        present(single, "G");
        delete(single, "G");

        System.out.println("All package tree tests passed.");
    }
}