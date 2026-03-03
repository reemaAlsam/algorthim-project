import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.io.IOException;

public class greedy {
    public static void main(String[] args) throws IOException {
        BufferedImage image = ImageIO.read(new File("cartoon.jpg"));
        ImageIO.write(image, "jpg", new File("Step1_Original.jpg"));

        BufferedImage energyImage = generateEnergyImage(image);
        ImageIO.write(energyImage, "jpg", new File("Step2_EnergyMap.jpg"));

        BufferedImage seamImage = visualizeGreedySeam(image);
        ImageIO.write(seamImage, "jpg", new File("Step3_Seams.jpg"));

        BufferedImage modifiedImage = deleteGreedySeams(image, 20);
        ImageIO.write(modifiedImage, "jpg", new File("Step5_Final.jpg"));

        System.out.println("Greedy seam carving complete!");
    }

    private static BufferedImage generateEnergyImage(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        BufferedImage energyImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        double[][] energyTable = calculateEnergyTable(image);

        double maxEnergy = 0;
        for (double[] row : energyTable)
            for (double energy : row)
                if (energy > maxEnergy) maxEnergy = energy;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int intensity = (int) (255 * energyTable[y][x] / maxEnergy);
                energyImage.setRGB(x, y, new Color(intensity, intensity, intensity).getRGB());
            }
        }
        return energyImage;
    }

    private static BufferedImage visualizeGreedySeam(BufferedImage image) {
        BufferedImage copy = new BufferedImage(image.getWidth(), image.getHeight(), image.getType());
        Graphics g = copy.getGraphics();
        g.drawImage(image, 0, 0, null);

        double[][] energyTable = calculateEnergyTable(image);
        int[] seam = findGreedySeam(energyTable);

        for (int y = 0; y < seam.length; y++) {
            copy.setRGB(seam[y], y, Color.RED.getRGB());
        }

        return copy;
    }

    private static double[][] calculateEnergyTable(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        double[][] table = new double[height][width];

        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                table[y][x] = calculatePixelEnergy(image, x, y);

        return table;
    }

    private static double calculatePixelEnergy(BufferedImage image, int x, int y) {
        int w = image.getWidth(), h = image.getHeight();
        double a = getBrightness(image, x - 1, y - 1, w, h);
        double b = getBrightness(image, x, y - 1, w, h);
        double c = getBrightness(image, x + 1, y - 1, w, h);
        double d = getBrightness(image, x - 1, y, w, h);
        double f = getBrightness(image, x + 1, y, w, h);
        double g = getBrightness(image, x - 1, y + 1, w, h);
        double h1 = getBrightness(image, x, y + 1, w, h);
        double i = getBrightness(image, x + 1, y + 1, w, h);

        double xEnergy = a + 2 * d + g - c - 2 * f - i;
        double yEnergy = a + 2 * b + c - g - 2 * h1 - i;

        return Math.sqrt(xEnergy * xEnergy + yEnergy * yEnergy);
    }

    private static double getBrightness(BufferedImage image, int x, int y, int w, int h) {
        if (x < 0 || x >= w || y < 0 || y >= h) return 0;
        int rgb = image.getRGB(x, y);
        return ((rgb >> 16) & 0xff) + ((rgb >> 8) & 0xff) + (rgb & 0xff);
    }

    private static int[] findGreedySeam(double[][] energy) {
        int height = energy.length;
        int width = energy[0].length;
        int[] seam = new int[height];

        // Start from the pixel with minimum energy in the first row
        int minX = 0;
        for (int x = 1; x < width; x++) {
            if (energy[0][x] < energy[0][minX]) minX = x;
        }

        seam[0] = minX;

        for (int y = 1; y < height; y++) {
            int prevX = seam[y - 1];
            int bestX = prevX;
            double bestEnergy = energy[y][prevX];

            if (prevX > 0 && energy[y][prevX - 1] < bestEnergy) {
                bestX = prevX - 1;
                bestEnergy = energy[y][bestX];
            }

            if (prevX < width - 1 && energy[y][prevX + 1] < bestEnergy) {
                bestX = prevX + 1;
            }

            seam[y] = bestX;
        }

        return seam;
    }

    private static BufferedImage deleteGreedySeams(BufferedImage image, int numSeams) {
        int height = image.getHeight();
        int width = image.getWidth();

        for (int i = 0; i < numSeams; i++) {
            double[][] energyTable = calculateEnergyTable(image);
            int[] seam = findGreedySeam(energyTable);

            BufferedImage newImage = new BufferedImage(width - 1, height, image.getType());

            for (int y = 0; y < height; y++) {
                int seamX = seam[y];
                for (int x = 0; x < seamX; x++)
                    newImage.setRGB(x, y, image.getRGB(x, y));
                for (int x = seamX + 1; x < width; x++)
                    newImage.setRGB(x - 1, y, image.getRGB(x, y));
            }

            image = newImage;
            width--;
        }

        return image;
    }
}
