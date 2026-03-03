import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.io.IOException;

public class DP {
    public static void main(String[] args) throws IOException {
        long startTime = System.nanoTime(); // Start time

        BufferedImage image = ImageIO.read(new File("tower.jpg"));
        
        // Step 1: Save original energy map
        BufferedImage energyMap = generateEnergyImage(image);
        ImageIO.write(energyMap, "jpg", new File("Step1_EnergyMap.jpg"));
        
        // Step 2: Visualize seams on image
        BufferedImage seamImage = visualizeSeams(image);
        ImageIO.write(seamImage, "jpg", new File("Step2_SeamsOnImage.jpg"));
        
        // Step 3: Delete seams
        BufferedImage modifiedImage = DeleteSeamsFromImage(image, 20);
        ImageIO.write(modifiedImage, "jpg", new File("Step3_ImageWithoutSeams.jpg"));

        long endTime = System.nanoTime(); // End time
        System.out.println("Images are ready! Go check!");
        
        // Calculate execution time
        double elapsedTime = (endTime - startTime) / 1_000_000.0;
        System.out.println("Execution Time: " + elapsedTime + " ms");
    }

    private static BufferedImage generateEnergyImage(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        double[][] energyTable = calculateTotalEnergyTable(image);
        double maxEnergy = 0;
        
        for (double[] row : energyTable)
            for (double energy : row)
                if (energy > maxEnergy) maxEnergy = energy;
        
        BufferedImage energyImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        
        for (int i = 0; i < width; i++) {
            for (int j = 0; j < height; j++) {
                int intensity = (int)(255 * energyTable[i][j] / maxEnergy);
                Color color = new Color(intensity, intensity, intensity);
                energyImage.setRGB(i, j, color.getRGB());
            }
        }
        return energyImage;
    }

    private static BufferedImage visualizeSeams(BufferedImage image) {
        BufferedImage copy = new BufferedImage(image.getWidth(), image.getHeight(), image.getType());
        Graphics g = copy.getGraphics();
        g.drawImage(image, 0, 0, null);

        double[][] energyTable = calculateTotalEnergyTable(image);
        int[] seam = FindLowestEnergy(energyTable);

        for (int row = 0; row < seam.length; row++) {
            int col = seam[row];
            if (col >= 0 && col < image.getWidth())
                copy.setRGB(col, row, Color.RED.getRGB());
        }

        return copy;
    }

    private static double[][] calculateTotalEnergyTable(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        double[][] energyTable = new double[width][height];

        for (int i = 0; i < width; i++) {
            for (int j = 0; j < height; j++) {
                energyTable[i][j] = calculatePixelEnergy(image, i, j);
            }
        }
        return energyTable;
    }

    private static double calculatePixelEnergy(BufferedImage image, int i, int j) {
        int width = image.getWidth(), height = image.getHeight();
        double a = getBrightness(image, i - 1, j - 1, width, height);
        double b = getBrightness(image, i, j - 1, width, height);
        double c = getBrightness(image, i + 1, j - 1, width, height);
        double d = getBrightness(image, i - 1, j, width, height);
        double f = getBrightness(image, i + 1, j, width, height);
        double g = getBrightness(image, i - 1, j + 1, width, height);
        double h = getBrightness(image, i, j + 1, width, height);
        double iVal = getBrightness(image, i + 1, j + 1, width, height);

        double xEnergy = a + 2 * d + g - c - 2 * f - iVal;
        double yEnergy = a + 2 * b + c - g - 2 * h - iVal;

        return Math.sqrt(xEnergy * xEnergy + yEnergy * yEnergy);
    }

    private static double getBrightness(BufferedImage image, int x, int y, int width, int height) {
        if (x < 0 || x >= width || y < 0 || y >= height) return 0;
        int rgb = image.getRGB(x, y);
        return ((rgb >> 16) & 0xff) + ((rgb >> 8) & 0xff) + (rgb & 0xff);
    }

    private static int[] FindLowestEnergy(double[][] energyTable) {
        int height = energyTable[0].length;
        int width = energyTable.length;
        int[] Seam = new int[height];
        boolean flag = true;

        for (int i = 0; i < width; i++) {
            int[] temp = new int[height];
            double Sum = FindLowestEnergySeamDP(energyTable, 0, i, temp);

            if (flag || Sum < FindLowestEnergySeamDP(energyTable, 0, Seam[0], Seam)) {
                System.arraycopy(temp, 0, Seam, 0, height);
                flag = false;
            }
        }
        return Seam;
    }

    private static BufferedImage DeleteSeamsFromImage(BufferedImage image, int SeamNum) {
        int height = image.getHeight();
        int width = image.getWidth();

        for (int i = 0; i < SeamNum; i++) {
            double[][] energyTable = calculateTotalEnergyTable(image);
            int[] seam = FindLowestEnergy(energyTable);

            BufferedImage newImage = new BufferedImage(width - 1, height, image.getType());

            for (int row = 0; row < seam.length && row < height; row++) {
                int pixCol = seam[row];
                if (pixCol < 0 || pixCol >= width) continue;
                for (int col = 0; col < pixCol; col++) {
                    newImage.setRGB(col, row, image.getRGB(col, row));
                }
                for (int col = pixCol + 1; col < width; col++) {
                    newImage.setRGB(col - 1, row, image.getRGB(col, row));
                }
            }
            image = newImage;
            width--;
        }
        return image;
    }

    private static double FindLowestEnergySeamDP(double[][] energyTable, int row, int column, int[] seam) {
        int height = energyTable[0].length;
        int width = energyTable.length;
        double[][] dp = new double[width][height];
        int[][] prevColumn = new int[width][height];

        for (int i = 0; i < width; i++) {
            dp[i][0] = energyTable[i][0];
        }

        for (int j = 1; j < height; j++) {
            for (int i = 0; i < width; i++) {
                double minEnergy = dp[i][j - 1];
                prevColumn[i][j] = i;

                if (i > 0 && dp[i - 1][j - 1] < minEnergy) {
                    minEnergy = dp[i - 1][j - 1];
                    prevColumn[i][j] = i - 1;
                }
                if (i < width - 1 && dp[i + 1][j - 1] < minEnergy) {
                    minEnergy = dp[i + 1][j - 1];
                    prevColumn[i][j] = i + 1;
                }

                dp[i][j] = energyTable[i][j] + minEnergy;
            }
        }

        int minIndex = 0;
        double minTotalEnergy = dp[0][height - 1];
        for (int i = 1; i < width; i++) {
            if (dp[i][height - 1] < minTotalEnergy) {
                minTotalEnergy = dp[i][height - 1];
                minIndex = i;
            }
        }

        int i = minIndex;
        for (int j = height - 1; j >= 0; j--) {
            seam[j] = i;
            i = prevColumn[i][j];
        }

        return minTotalEnergy;
    }
}
